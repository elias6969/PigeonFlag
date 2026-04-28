package com.pigeongate.flag;

import com.pigeongate.domain.FeatureFlag;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Pure-function flag evaluator. No Spring or persistence dependencies, which
 * makes it easy to test exhaustively. Caller is responsible for loading the
 * flag and passing it in.
 */
@Component
public class FlagEvaluator {

    public EvaluationResult evaluate(FeatureFlag flag, EvaluationContext context) {
        if (flag == null) {
            return new EvaluationResult(null, false, EvaluationResult.Reason.FLAG_NOT_FOUND);
        }
        if (flag.isArchived()) {
            return new EvaluationResult(flag.getFlagKey(), false, EvaluationResult.Reason.FLAG_ARCHIVED);
        }

        EvaluationContext effective = context == null ? EvaluationContext.anonymous() : context;

        for (FlagRule rule : flag.getRules()) {
            switch (rule) {
                case FlagRule.UserList ul -> {
                    if (effective.userId() != null && ul.userIds().contains(effective.userId())) {
                        return new EvaluationResult(
                                flag.getFlagKey(), ul.serveWhenMatched(),
                                EvaluationResult.Reason.USER_LIST_MATCH);
                    }
                }
                case FlagRule.AttributeMatch am -> {
                    String value = effective.attributes().get(am.attribute());
                    if (value != null && value.equals(am.equals())) {
                        return new EvaluationResult(
                                flag.getFlagKey(), am.serveWhenMatched(),
                                EvaluationResult.Reason.ATTRIBUTE_MATCH);
                    }
                }
                case FlagRule.PercentageRollout pr -> {
                    if (effective.userId() == null) {
                        continue;
                    }
                    int bucket = bucketFor(flag.getFlagKey(), effective.userId());
                    if (bucket < pr.percentage()) {
                        return new EvaluationResult(
                                flag.getFlagKey(), pr.serveWhenMatched(),
                                EvaluationResult.Reason.PERCENTAGE_ROLLOUT);
                    }
                }
            }
        }

        return new EvaluationResult(
                flag.getFlagKey(), flag.isDefaultEnabled(), EvaluationResult.Reason.DEFAULT);
    }

    /**
     * Stable bucket assignment in [0, 100). Hashing flag key + user id with
     * SHA-256 gives a uniform distribution and decouples buckets across flags
     * (a user that lands in the unlucky 5% of one rollout is not automatically
     * in the unlucky 5% of every rollout).
     */
    int bucketFor(String flagKey, String userId) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] input = (flagKey + ":" + userId).getBytes(StandardCharsets.UTF_8);
            byte[] hash = digest.digest(input);
            int leading = ((hash[0] & 0xFF) << 24)
                    | ((hash[1] & 0xFF) << 16)
                    | ((hash[2] & 0xFF) << 8)
                    | (hash[3] & 0xFF);
            return Math.floorMod(leading, 100);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
