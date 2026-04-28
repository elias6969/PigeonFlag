package com.pigeongate.flag;

/**
 * Result of evaluating a flag: whether it is enabled and why. The reason is
 * exposed in the API response so integrators can debug rollouts without
 * guessing.
 */
public record EvaluationResult(String flagKey, boolean enabled, Reason reason) {

    public enum Reason {
        FLAG_NOT_FOUND,
        FLAG_ARCHIVED,
        DEFAULT,
        USER_LIST_MATCH,
        ATTRIBUTE_MATCH,
        PERCENTAGE_ROLLOUT
    }
}
