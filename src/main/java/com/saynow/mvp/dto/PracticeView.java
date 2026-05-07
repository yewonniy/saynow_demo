package com.saynow.mvp.dto;

import com.saynow.mvp.model.Prompt;
import com.saynow.mvp.model.PromptState;
import java.util.List;

public record PracticeView(
        boolean feedbackMode,
        String headline,
        String subline,
        String label,
        String question,
        String hint,
        String rescueAnswer,
        boolean followUp,
        PromptState promptState,
        boolean started,
        FeedbackView feedback,
        List<Prompt> prompts
) {
    public static PracticeView prompt(String headline,
                                      String subline,
                                      String label,
                                      String question,
                                      String hint,
                                      String rescueAnswer,
                                      boolean followUp,
                                      PromptState promptState,
                                      boolean started) {
        return new PracticeView(false, headline, subline, label, question, hint, rescueAnswer, followUp, promptState, started, null, List.of());
    }

    public static PracticeView feedback(FeedbackView feedback, List<Prompt> prompts) {
        return new PracticeView(true, "대화가 끝났어요", "먼저 들렸는지부터 봅니다", "", "", "", "", false, PromptState.DONE, false, feedback, prompts);
    }
}
