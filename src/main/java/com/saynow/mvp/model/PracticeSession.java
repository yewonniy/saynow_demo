package com.saynow.mvp.model;

import com.saynow.mvp.dto.FeedbackView;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class PracticeSession implements Serializable {

    private final Scenario scenario;
    private final List<Prompt> prompts;
    private FlowState flowState;
    private PromptState promptState;
    private boolean started;
    private FeedbackView feedback;

    private PracticeSession(Scenario scenario, List<Prompt> prompts) {
        this.scenario = scenario;
        this.prompts = prompts;
        this.flowState = FlowState.OPENING;
        this.promptState = PromptState.IDLE;
        this.started = false;
    }

    public static PracticeSession fresh(Scenario scenario) {
        List<Prompt> prompts = new ArrayList<>();
        prompts.add(scenario.firstPrompt());
        return new PracticeSession(scenario, prompts);
    }

    public Prompt currentPrompt() {
        return prompts.get(prompts.size() - 1);
    }

    public boolean isOnFirstPrompt() {
        return prompts.size() == 1;
    }

    public void moveToSecondPrompt(Prompt secondPrompt) {
        prompts.add(secondPrompt);
        flowState = FlowState.FOLLOW_UP;
        promptState = PromptState.IDLE;
        started = false;
    }

    public void complete(FeedbackView feedbackView) {
        this.feedback = feedbackView;
        this.flowState = FlowState.FEEDBACK;
        this.promptState = PromptState.DONE;
        this.started = false;
    }

    public Scenario getScenario() {
        return scenario;
    }

    public List<Prompt> getPrompts() {
        return prompts;
    }

    public FlowState getFlowState() {
        return flowState;
    }

    public void setFlowState(FlowState flowState) {
        this.flowState = flowState;
    }

    public PromptState getPromptState() {
        return promptState;
    }

    public void setPromptState(PromptState promptState) {
        this.promptState = promptState;
    }

    public boolean isStarted() {
        return started;
    }

    public void setStarted(boolean started) {
        this.started = started;
    }

    public FeedbackView getFeedback() {
        return feedback;
    }
}
