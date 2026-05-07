const primaryAction = document.getElementById("primaryAction");
const typingToggle = document.getElementById("typingToggle");
const typingPanel = document.getElementById("typingPanel");
const typingSubmit = document.getElementById("typingSubmit");
const typedAnswer = document.getElementById("typedAnswer");
const questionText = document.getElementById("questionText");
const transcriptInput = document.getElementById("transcriptInput");
const modeInput = document.getElementById("modeInput");
const voiceForm = document.getElementById("voiceForm");
const freezeForm = document.getElementById("freezeForm");
const retryForm = document.getElementById("retryForm");
const ring = document.querySelector(".ring");
const ringCount = document.querySelector(".ring-count");
const ringCaption = document.getElementById("ringCaption");

let activeTimer = null;
let remaining = 3;
let recognition = null;
let utterance = null;
let audioContext = null;
let analyser = null;
let microphoneStream = null;
let microphoneSource = null;
let soundCheckFrame = null;
let questionTokens = [];
let questionWords = [];
let timerStoppedBySpeech = false;
let transcriptionSubmitted = false;
let latestTranscript = "";
let finalTranscript = "";
let interimTranscript = "";
let silenceTimeout = null;
let selectedVoice = null;

const SpeechRecognitionApi = window.SpeechRecognition || window.webkitSpeechRecognition;
const SpeechSynthesisApi = window.speechSynthesis;
const question = questionText ? questionText.dataset.question || questionText.textContent.trim() : "";

function setRingCaption(text) {
    if (ringCaption) {
        ringCaption.textContent = text;
    }
}

function buildQuestionTokens(text) {
    const words = text.match(/\S+\s*/g) || [];
    let cursor = 0;
    return words.map((word) => {
        const cleanWord = word;
        const start = cursor;
        cursor += cleanWord.length;
        return {
            text: cleanWord,
            start,
            end: cursor
        };
    });
}

function renderQuestion(text) {
    if (!questionText) {
        return;
    }

    questionTokens = buildQuestionTokens(text);
    questionText.innerHTML = "";
    questionWords = questionTokens.map((token, index) => {
        const span = document.createElement("span");
        span.className = "question-word";
        span.dataset.index = String(index);
        span.textContent = token.text;
        questionText.appendChild(span);
        return span;
    });
}

function highlightWordByCharIndex(charIndex) {
    if (!questionTokens.length) {
        return;
    }

    const activeIndex = questionTokens.findIndex((token) => charIndex >= token.start && charIndex < token.end);
    questionWords.forEach((word, index) => {
        word.classList.toggle("is-active", index === activeIndex);
    });
}

function clearWordHighlight() {
    questionWords.forEach((word) => word.classList.remove("is-active"));
}

function choosePreferredVoice() {
    if (selectedVoice) {
        return selectedVoice;
    }

    if (!SpeechSynthesisApi) {
        return null;
    }

    const voices = SpeechSynthesisApi.getVoices();
    if (!voices.length) {
        return null;
    }

    const preferredNames = ["Serena", "Google UK English Female"];

    for (const name of preferredNames) {
        const matched = voices.find((voice) => voice.name === name);
        if (matched) {
            selectedVoice = matched;
            return selectedVoice;
        }
    }

    return null;
}

function updateRing() {
    if (!ring || !ringCount) {
        return;
    }
    const progress = (remaining / 3) * 360;
    ring.style.setProperty("--progress", `${progress}deg`);
    ringCount.textContent = remaining > 0 ? String(remaining) : "...";
}

function stopTimer() {
    if (activeTimer) {
        window.clearInterval(activeTimer);
        activeTimer = null;
    }
}

function clearSilenceTimeout() {
    if (silenceTimeout) {
        window.clearTimeout(silenceTimeout);
        silenceTimeout = null;
    }
}

function closeMicrophone() {
    if (soundCheckFrame) {
        window.cancelAnimationFrame(soundCheckFrame);
        soundCheckFrame = null;
    }

    if (microphoneSource) {
        microphoneSource.disconnect();
        microphoneSource = null;
    }

    if (microphoneStream) {
        microphoneStream.getTracks().forEach((track) => track.stop());
        microphoneStream = null;
    }

    if (audioContext) {
        audioContext.close();
        audioContext = null;
    }

    analyser = null;
}

function stopRecognition() {
    clearSilenceTimeout();
    if (recognition) {
        recognition.onresult = null;
        recognition.onerror = null;
        recognition.onend = null;
        recognition.stop();
        recognition = null;
    }
}

function stopSpeaking() {
    if (SpeechSynthesisApi) {
        SpeechSynthesisApi.cancel();
    }
    utterance = null;
    clearWordHighlight();
}

function submitVoice(transcript, mode) {
    stopTimer();
    closeMicrophone();
    stopRecognition();
    stopSpeaking();
    transcriptionSubmitted = true;
    clearSilenceTimeout();
    transcriptInput.value = transcript;
    modeInput.value = mode;
    voiceForm.submit();
}

function submitFreeze() {
    stopTimer();
    closeMicrophone();
    stopRecognition();
    stopSpeaking();
    clearSilenceTimeout();
    freezeForm.submit();
}

function runCountdown() {
    remaining = 3;
    timerStoppedBySpeech = false;
    updateRing();
    setRingCaption(isFollowUp ? "쉬운 말로 시작" : "말문을 여는 중");

    activeTimer = window.setInterval(() => {
        remaining -= 1;
        updateRing();

        if (remaining <= 0) {
            stopTimer();
            submitFreeze();
        }
    }, 1000);
}

function stopTimerForSpeech() {
    if (timerStoppedBySpeech) {
        return;
    }
    timerStoppedBySpeech = true;
    stopTimer();
    ringCount.textContent = "...";
    setRingCaption("좋아요, 계속 말해보세요");
}

function monitorSoundLevel() {
    if (!analyser) {
        return;
    }

    const buffer = new Uint8Array(analyser.fftSize);
    let soundFrames = 0;

    const detect = () => {
        if (!analyser) {
            return;
        }

        analyser.getByteTimeDomainData(buffer);
        let peak = 0;
        for (let index = 0; index < buffer.length; index += 1) {
            peak = Math.max(peak, Math.abs(buffer[index] - 128));
        }

        if (peak > 10) {
            soundFrames += 1;
        } else {
            soundFrames = 0;
        }

        if (soundFrames >= 2) {
            stopTimerForSpeech();
            return;
        }

        soundCheckFrame = window.requestAnimationFrame(detect);
    };

    soundCheckFrame = window.requestAnimationFrame(detect);
}

async function startMicrophoneMonitor() {
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
        setRingCaption("마이크 접근이 없으면 타이핑으로 이어갈 수 있어요");
        typingPanel.hidden = false;
        return;
    }

    try {
        microphoneStream = await navigator.mediaDevices.getUserMedia({ audio: true });
        audioContext = new AudioContext();
        analyser = audioContext.createAnalyser();
        analyser.fftSize = 1024;
        microphoneSource = audioContext.createMediaStreamSource(microphoneStream);
        microphoneSource.connect(analyser);
        monitorSoundLevel();
    } catch (error) {
        setRingCaption("마이크 권한이 없으면 타이핑으로 이어갈 수 있어요");
        typingPanel.hidden = false;
    }
}

function startRecognition() {
    if (!SpeechRecognitionApi) {
        setRingCaption("브라우저가 자동 전사를 지원하지 않아 타이핑으로 이어가요");
        typingPanel.hidden = false;
        typedAnswer.focus();
        return;
    }

    latestTranscript = "";
    finalTranscript = "";
    interimTranscript = "";
    recognition = new SpeechRecognitionApi();
    recognition.lang = "en-US";
    recognition.interimResults = true;
    recognition.maxAlternatives = 1;
    recognition.continuous = true;

    let heard = false;

    recognition.onresult = (event) => {
        for (let index = event.resultIndex; index < event.results.length; index += 1) {
            const segment = event.results[index][0].transcript.trim();
            if (!segment) {
                continue;
            }

            if (event.results[index].isFinal) {
                finalTranscript = `${finalTranscript} ${segment}`.trim();
                interimTranscript = "";
            } else {
                interimTranscript = segment;
            }
        }

        const transcript = `${finalTranscript} ${interimTranscript}`.trim();

        if (transcript) {
            heard = true;
            stopTimerForSpeech();
            latestTranscript = transcript;
            setRingCaption("듣는 중...");
            clearSilenceTimeout();
            silenceTimeout = window.setTimeout(() => {
                if (latestTranscript && !transcriptionSubmitted) {
                    stopRecognition();
                    submitVoice(latestTranscript, "VOICE");
                }
            }, 1200);
        }
    };

    recognition.onerror = () => {
        if (!heard) {
            typingPanel.hidden = false;
        }
    };

    recognition.onend = () => {
        if (latestTranscript && !transcriptionSubmitted) {
            submitVoice(latestTranscript, "VOICE");
            return;
        }

        if (!heard && !transcriptionSubmitted && promptState !== "FROZEN") {
            setRingCaption("안 들리면 타이핑으로 이어갈 수 있어요");
            return;
        }

        if (heard && !transcriptionSubmitted) {
            setRingCaption("조금 더 말하거나 타이핑으로 이어갈 수 있어요");
            typingPanel.hidden = false;
        }
    };

    recognition.start();
}

async function startListeningPhase() {
    runCountdown();
    startRecognition();
    await startMicrophoneMonitor();
}

function speakQuestion() {
    if (!question) {
        return;
    }

    stopTimer();
    closeMicrophone();
    stopRecognition();
    stopSpeaking();
    transcriptionSubmitted = false;
    renderQuestion(question);
    setRingCaption("질문을 읽는 중");
    ringCount.textContent = "...";

    if (!SpeechSynthesisApi) {
        startListeningPhase();
        return;
    }

    utterance = new SpeechSynthesisUtterance(question);
    utterance.lang = "en-US";
    utterance.rate = 1;
    utterance.pitch = 1;
    utterance.voice = choosePreferredVoice();

    utterance.onboundary = (event) => {
        if (event.name === "word" || event.charIndex >= 0) {
            highlightWordByCharIndex(event.charIndex);
        }
    };

    utterance.onend = () => {
        clearWordHighlight();
        startListeningPhase();
    };

    utterance.onerror = () => {
        clearWordHighlight();
        startListeningPhase();
    };

    SpeechSynthesisApi.cancel();
    SpeechSynthesisApi.speak(utterance);
}

function beginPrompt() {
    if (promptState === "FROZEN") {
        retryForm.submit();
        return;
    }

    speakQuestion();
}

if (primaryAction) {
    primaryAction.addEventListener("click", beginPrompt);
}

if (typingToggle) {
    typingToggle.addEventListener("click", () => {
        typingPanel.hidden = !typingPanel.hidden;
        if (!typingPanel.hidden) {
            typedAnswer.focus();
        }
    });
}

if (typingSubmit) {
    typingSubmit.addEventListener("click", () => {
        const value = typedAnswer.value.trim();
        if (!value) {
            typedAnswer.focus();
            return;
        }
        submitVoice(value, "TYPING");
    });
}

window.addEventListener("beforeunload", () => {
    stopTimer();
    closeMicrophone();
    stopRecognition();
    stopSpeaking();
});

renderQuestion(question);

if (SpeechSynthesisApi) {
    SpeechSynthesisApi.onvoiceschanged = () => {
        choosePreferredVoice();
    };
}

let voicesReady = false;

if (SpeechSynthesisApi) {
    SpeechSynthesisApi.onvoiceschanged = () => {
        voicesReady = true;
    };
}

function speakSafe() {
    if (!voicesReady) {
        setTimeout(speakSafe, 50);
        return;
    }
    speakQuestion();
}

if (!isFeedbackMode && promptState !== "FROZEN") {
    window.addEventListener("load", speakSafe);
} else {
    updateRing();
}
