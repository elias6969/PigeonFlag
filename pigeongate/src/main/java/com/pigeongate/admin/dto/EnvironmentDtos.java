package com.pigeongate.admin.dto;

import com.pigeongate.domain.Environment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public final class EnvironmentDtos {

    private EnvironmentDtos() {
    }

    public record CreateRequest(@NotBlank @Size(max = 120) String name) {
    }

    public record View(Long id, Long projectId, String name, String slug, OffsetDateTime createdAt) {

        public static View from(Environment e) {
            return new View(e.getId(), e.getProject().getId(), e.getName(), e.getSlug(), e.getCreatedAt());
        }
    }
}
