package com.saynow.mvp.model;

import java.io.Serializable;

public class Prompt implements Serializable {

    private final String question;
    private final String hint;
    private final String rescueAnswer;
    private String answer;
    private ResponseMode mode;
    private boolean answered;

    public Prompt(String question, String hint, String rescueAnswer) {
        this.question = question;
        this.hint = hint;
        this.rescueAnswer = rescueAnswer;
    }

    public String getQuestion() {
        return question;
    }

    public String getHint() {
        return hint;
    }

    public String getRescueAnswer() {
        return rescueAnswer;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public ResponseMode getMode() {
        return mode;
    }

    public void setMode(ResponseMode mode) {
        this.mode = mode;
    }

    public boolean isAnswered() {
        return answered;
    }

    public void setAnswered(boolean answered) {
        this.answered = answered;
    }
}
