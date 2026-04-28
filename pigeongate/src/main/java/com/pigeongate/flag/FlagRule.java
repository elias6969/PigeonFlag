package com.pigeongate.flag;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.util.List;

/**
 * A rule evaluated in order for a flag. The first matching rule decides the
 * result; if no rule matches we fall back to the flag's defaultEnabled value.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = FlagRule.UserList.class, name = "user_list"),
        @JsonSubTypes.Type(value = FlagRule.AttributeMatch.class, name = "attribute"),
        @JsonSubTypes.Type(value = FlagRule.PercentageRollout.class, name = "percentage")
})
public sealed interface FlagRule {

    /**
     * Returns the value the rule will serve if it matches the given context.
     * Implementations should never throw on unexpected context fields.
     */
    boolean serveWhenMatched();

    /**
     * Allow- or deny-list of explicit user ids. If {@code enabled} is true,
     * matching users are turned on; otherwise turned off.
     */
    record UserList(List<String> userIds, boolean enabled) implements FlagRule {
        public UserList {
            userIds = userIds == null ? List.of() : List.copyOf(userIds);
        }

        @Override
        public boolean serveWhenMatched() {
            return enabled;
        }
    }

    /**
     * Match on a single context attribute (string equality). Useful for cases
     * like {@code plan == "pro"} or {@code country == "DE"}.
     */
    record AttributeMatch(String attribute, String equals, boolean enabled) implements FlagRule {
        @Override
        public boolean serveWhenMatched() {
            return enabled;
        }
    }

    /**
     * Stable percentage rollout. A user with the same id will always land in
     * the same bucket for a given flag, so the rollout ramps without flapping.
     */
    record PercentageRollout(int percentage) implements FlagRule {
        public PercentageRollout {
            if (percentage < 0 || percentage > 100) {
                throw new IllegalArgumentException("percentage must be between 0 and 100");
            }
        }

        @Override
        public boolean serveWhenMatched() {
            return true;
        }
    }
}
