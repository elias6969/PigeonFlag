package com.pigeongate.admin.dto;

import com.pigeongate.domain.FeatureFlag;
import com.pigeongate.flag.FlagRule;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.List;

public final class FeatureFlagDtos {

    private FeatureFlagDtos() {
    }

    public record CreateRequest(
            @NotBlank @Pattern(regexp = "^[a-z0-9][a-z0-9._-]*$",
                    message = "must be lowercase letters/numbers and . _ -")
            @Size(max = 120) String flagKey,
            @Size(max = 500) String description,
            boolean defaultEnabled,
            List<FlagRule> rules) {
    }

    public record UpdateRequest(
            @Size(max = 500) String description,
            Boolean defaultEnabled,
            List<FlagRule> rules,
            Boolean archived) {
    }

    public record View(Long id, String flagKey, String description, boolean defaultEnabled,
                       List<FlagRule> rules, boolean archived,
                       OffsetDateTime createdAt, OffsetDateTime updatedAt) {

        public static View from(FeatureFlag f) {
            return new View(f.getId(), f.getFlagKey(), f.getDescription(), f.isDefaultEnabled(),
                    f.getRules(), f.isArchived(), f.getCreatedAt(), f.getUpdatedAt());
        }
    }
}
