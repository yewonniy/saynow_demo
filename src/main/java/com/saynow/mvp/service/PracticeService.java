package com.saynow.mvp.service;

import com.saynow.mvp.dto.FeedbackView;
import com.saynow.mvp.dto.PracticeView;
import com.saynow.mvp.model.FlowState;
import com.saynow.mvp.model.PracticeSession;
import com.saynow.mvp.model.Prompt;
import com.saynow.mvp.model.PromptState;
import com.saynow.mvp.model.ResponseMode;
import com.saynow.mvp.model.Scenario;
import com.saynow.mvp.repository.PracticeSessionRepository;
import jakarta.servlet.http.HttpSession;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class PracticeService {

    private final PracticeSessionRepository practiceSessionRepository;

    public PracticeService(PracticeSessionRepository practiceSessionRepository) {
        this.practiceSessionRepository = practiceSessionRepository;
    }

    public PracticeSession initializeSession(HttpSession session) {
        return practiceSessionRepository.find(session)
                .orElseGet(() -> practiceSessionRepository.save(session, PracticeSession.fresh(seedScenario())));
    }

    public void reset(HttpSession session) {
        practiceSessionRepository.save(session, PracticeSession.fresh(seedScenario()));
    }

    public void startPrompt(PracticeSession practiceSession) {
        practiceSession.setStarted(true);
        practiceSession.setPromptState(PromptState.LISTENING);
    }

    public void retryCurrentPrompt(PracticeSession practiceSession) {
        practiceSession.setPromptState(PromptState.LISTENING);
    }

    public void markFreeze(PracticeSession practiceSession) {
        practiceSession.setPromptState(PromptState.FROZEN);
    }

    public void submitResponse(PracticeSession practiceSession, String transcript, ResponseMode mode) {
        String normalizedTranscript = normalizeTranscript(transcript);
        Prompt currentPrompt = practiceSession.currentPrompt();
        currentPrompt.setAnswer(normalizedTranscript);
        currentPrompt.setMode(mode);
        currentPrompt.setAnswered(true);

        if (practiceSession.isOnFirstPrompt()) {
            practiceSession.moveToSecondPrompt(buildFollowUp(currentPrompt));
            practiceSession.setPromptState(PromptState.LISTENING);
            return;
        }

        practiceSession.complete(buildFeedback(practiceSession));
    }

    public PracticeView buildPracticeView(PracticeSession practiceSession) {
        if (practiceSession.getFlowState() == FlowState.FEEDBACK) {
            return PracticeView.feedback(practiceSession.getFeedback(), practiceSession.getPrompts());
        }

        Prompt prompt = practiceSession.currentPrompt();
        boolean followUp = practiceSession.getFlowState() == FlowState.FOLLOW_UP;
        boolean frozen = practiceSession.getPromptState() == PromptState.FROZEN;

        String headline = frozen
                ? "잠깐 멈춘 상태"
                : (followUp ? "입국 심사 · 예상 밖 질문" : "입국 심사 · 1/3");
        String subline = frozen
                ? "대화는 계속 이어갈 수 있습니다"
                : (followUp ? "첫 세션에서는 추가 질문 1개만" : "먼저 준비된 답을 꺼내봅니다");

        return PracticeView.prompt(
                headline,
                subline,
                followUp ? "예상 밖 질문" : "현재 질문",
                prompt.getQuestion(),
                prompt.getHint(),
                prompt.getRescueAnswer(),
                followUp,
                practiceSession.getPromptState(),
                practiceSession.isStarted()
        );
    }

    private Scenario seedScenario() {
        Prompt firstPrompt = new Prompt(
                "Where will you stay?",
                "완벽한 문장보다 첫 단어가 먼저예요.",
                "I'll stay at a hotel"
        );
        return new Scenario("입국 심사", firstPrompt);
    }

    private Prompt buildFollowUp(Prompt firstPrompt) {
        String firstAnswer = firstPrompt.getAnswer().toLowerCase(Locale.ENGLISH);
        String starter = firstAnswer.contains("hotel") ? "I saved up for it..." : "My parents gave me...";
        return new Prompt(
                "How much money do you have for this trip?",
                "쉬운 말로 시작",
                starter
        );
    }

    private FeedbackView buildFeedback(PracticeSession practiceSession) {
        Prompt secondPrompt = practiceSession.getPrompts().get(1);
        String transcript = secondPrompt.getAnswer();
        boolean clearMeaning = isMeaningClear(transcript);
        String simpler = suggestSimpler(transcript);
        String natural = suggestNatural(transcript);

        return new FeedbackView(
                "좋았어요, 일단 말한 게 중요해요.",
                clearMeaning ? "의미는 충분히 전달됐어요." : "핵심 뜻은 보였고, 조금만 더 또렷하게 다듬으면 돼요.",
                simpler,
                natural,
                buildAiReply(transcript)
        );
    }

    private boolean isMeaningClear(String transcript) {
        String lower = transcript.toLowerCase(Locale.ENGLISH);
        return lower.contains("money") || lower.contains("parents") || lower.contains("for the trip");
    }

    private String suggestSimpler(String transcript) {
        String lower = transcript.toLowerCase(Locale.ENGLISH);
        if (lower.contains("parent")) {
            return "My parents gave me money for the trip.";
        }
        if (lower.contains("cash")) {
            return "I brought some cash for the trip.";
        }
        return "I have money for this trip.";
    }

    private String suggestNatural(String transcript) {
        String lower = transcript.toLowerCase(Locale.ENGLISH);
        if (lower.contains("parent")) {
            return "My parents gave me some spending money.";
        }
        if (lower.contains("cash")) {
            return "I brought some spending money with me.";
        }
        return "I have enough money for the trip.";
    }

    private String normalizeTranscript(String transcript) {
        String value = StringUtils.hasText(transcript) ? transcript.trim() : "";
        if (value.isEmpty()) {
            return "I am still trying.";
        }

        String normalized = value.substring(0, 1).toUpperCase(Locale.ENGLISH) + value.substring(1);
        if (!normalized.endsWith(".") && !normalized.endsWith("!") && !normalized.endsWith("?")) {
            normalized = normalized + ".";
        }
        return normalized;
    }

    private String buildAiReply(String transcript) {
        String lower = transcript.toLowerCase(Locale.ENGLISH);
        if (lower.contains("parent")) {
            return "So your parents gave you spending money?";
        }
        if (lower.contains("cash")) {
            return "Okay, so you brought cash for the trip?";
        }
        return "Okay, so you have money for the trip?";
    }
}
