package com.pigeongate.flag;

import java.util.Map;

/**
 * Caller-supplied context for one flag evaluation. {@code userId} is optional:
 * percentage rollouts and user list rules need it, but flag/default lookups do
 * not.
 */
public record EvaluationContext(String userId, Map<String, String> attributes) {

    public EvaluationContext {
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }

    public static EvaluationContext anonymous() {
        return new EvaluationContext(null, Map.of());
    }
}
