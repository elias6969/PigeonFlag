package com.pigeongate.flag;

import com.pigeongate.domain.FeatureFlag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FlagEvaluatorTest {

    private final FlagEvaluator evaluator = new FlagEvaluator();

    @Test
    void missingFlagIsDisabledWithReason() {
        EvaluationResult result = evaluator.evaluate(null, EvaluationContext.anonymous());

        assertThat(result.enabled()).isFalse();
        assertThat(result.reason()).isEqualTo(EvaluationResult.Reason.FLAG_NOT_FOUND);
    }

    @Test
    void archivedFlagIsAlwaysDisabled() {
        FeatureFlag flag = flag("checkout-v2", true, List.of());
        flag.setArchived(true);

        EvaluationResult result = evaluator.evaluate(flag, EvaluationContext.anonymous());

        assertThat(result.enabled()).isFalse();
        assertThat(result.reason()).isEqualTo(EvaluationResult.Reason.FLAG_ARCHIVED);
    }

    @Test
    void defaultEnabledFlagFallsBackToTrue() {
        FeatureFlag flag = flag("checkout-v2", true, List.of());

        EvaluationResult result = evaluator.evaluate(flag, EvaluationContext.anonymous());

        assertThat(result.enabled()).isTrue();
        assertThat(result.reason()).isEqualTo(EvaluationResult.Reason.DEFAULT);
    }

    @Test
    void userListAllowMatchesFirst() {
        FeatureFlag flag = flag("checkout-v2", false,
                List.of(new FlagRule.UserList(List.of("u-1", "u-2"), true)));

        EvaluationResult result = evaluator.evaluate(flag,
                new EvaluationContext("u-2", Map.of()));

        assertThat(result.enabled()).isTrue();
        assertThat(result.reason()).isEqualTo(EvaluationResult.Reason.USER_LIST_MATCH);
    }

    @Test
    void userListDenyOverridesDefault() {
        FeatureFlag flag = flag("checkout-v2", true,
                List.of(new FlagRule.UserList(List.of("blocked"), false)));

        EvaluationResult result = evaluator.evaluate(flag,
                new EvaluationContext("blocked", Map.of()));

        assertThat(result.enabled()).isFalse();
        assertThat(result.reason()).isEqualTo(EvaluationResult.Reason.USER_LIST_MATCH);
    }

    @Test
    void attributeMatchTurnsFlagOn() {
        FeatureFlag flag = flag("checkout-v2", false,
                List.of(new FlagRule.AttributeMatch("plan", "pro", true)));

        EvaluationResult result = evaluator.evaluate(flag,
                new EvaluationContext("u-1", Map.of("plan", "pro")));

        assertThat(result.enabled()).isTrue();
        assertThat(result.reason()).isEqualTo(EvaluationResult.Reason.ATTRIBUTE_MATCH);
    }

    @Test
    void percentageRolloutIsStableForSameUser() {
        FeatureFlag flag = flag("checkout-v2", false,
                List.of(new FlagRule.PercentageRollout(50)));
        EvaluationContext alice = new EvaluationContext("alice", Map.of());

        boolean first = evaluator.evaluate(flag, alice).enabled();
        for (int i = 0; i < 25; i++) {
            assertThat(evaluator.evaluate(flag, alice).enabled()).isEqualTo(first);
        }
    }

    @Test
    void percentageRolloutSplitsPopulationCloseToTarget() {
        FeatureFlag flag = flag("checkout-v2", false,
                List.of(new FlagRule.PercentageRollout(30)));

        int enabled = 0;
        int sample = 5_000;
        for (int i = 0; i < sample; i++) {
            EvaluationContext ctx = new EvaluationContext("user-" + i, Map.of());
            if (evaluator.evaluate(flag, ctx).enabled()) {
                enabled++;
            }
        }
        double share = enabled / (double) sample;
        // Allow a generous +/-3 percentage points; SHA-256 buckets are uniform.
        assertThat(share).isBetween(0.27, 0.33);
    }

    @Test
    void percentageRolloutSkippedWhenAnonymous() {
        FeatureFlag flag = flag("checkout-v2", false,
                List.of(new FlagRule.PercentageRollout(100)));

        EvaluationResult result = evaluator.evaluate(flag, EvaluationContext.anonymous());

        assertThat(result.enabled()).isFalse();
        assertThat(result.reason()).isEqualTo(EvaluationResult.Reason.DEFAULT);
    }

    @Test
    void rulesEvaluateInOrder() {
        FeatureFlag flag = flag("checkout-v2", false, List.of(
                new FlagRule.UserList(List.of("vip"), true),
                new FlagRule.PercentageRollout(0)));

        EvaluationResult viaUserList = evaluator.evaluate(flag,
                new EvaluationContext("vip", Map.of()));

        assertThat(viaUserList.reason()).isEqualTo(EvaluationResult.Reason.USER_LIST_MATCH);
    }

    private FeatureFlag flag(String key, boolean defaultEnabled, List<FlagRule> rules) {
        FeatureFlag flag = new FeatureFlag();
        flag.setFlagKey(key);
        flag.setDefaultEnabled(defaultEnabled);
        flag.setRules(rules);
        return flag;
    }
}
