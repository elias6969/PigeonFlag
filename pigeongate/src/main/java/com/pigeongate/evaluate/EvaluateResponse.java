package com.pigeongate.evaluate;

import com.pigeongate.flag.EvaluationResult;

public record EvaluateResponse(String flagKey, boolean enabled, EvaluationResult.Reason reason) {

    public static EvaluateResponse from(EvaluationResult result, String fallbackKey) {
        String key = result.flagKey() != null ? result.flagKey() : fallbackKey;
        return new EvaluateResponse(key, result.enabled(), result.reason());
    }
}
