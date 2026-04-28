package com.pigeongate.admin.dto;

import com.pigeongate.domain.Project;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public final class ProjectDtos {

    private ProjectDtos() {
    }

    public record CreateRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 500) String description) {
    }

    public record UpdateRequest(
            @Size(max = 120) String name,
            @Size(max = 500) String description) {
    }

    public record View(Long id, String name, String slug, String description,
                       OffsetDateTime createdAt, OffsetDateTime updatedAt) {

        public static View from(Project p) {
            return new View(p.getId(), p.getName(), p.getSlug(), p.getDescription(),
                    p.getCreatedAt(), p.getUpdatedAt());
        }
    }
}
