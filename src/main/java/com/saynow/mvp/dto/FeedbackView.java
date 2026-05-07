package com.saynow.mvp.dto;

import java.io.Serializable;

public record FeedbackView(
        String positiveMessage,
        String meaningMessage,
        String simplerExpression,
        String moreNaturalExpression,
        String aiReply
) implements Serializable {
}
