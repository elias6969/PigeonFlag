package com.pigeongate.evaluate;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record EvaluateRequest(
        @NotBlank String flagKey,
        String userId,
        Map<String, String> attributes
) {
}
