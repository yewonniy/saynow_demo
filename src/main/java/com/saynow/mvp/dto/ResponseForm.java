package com.saynow.mvp.dto;

import com.saynow.mvp.model.ResponseMode;
import jakarta.validation.constraints.NotNull;

public record ResponseForm(
        String transcript,
        @NotNull ResponseMode mode
) {
}
