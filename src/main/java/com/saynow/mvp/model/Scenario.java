package com.saynow.mvp.model;

import java.io.Serializable;

public record Scenario(String topic, Prompt firstPrompt) implements Serializable {
}
