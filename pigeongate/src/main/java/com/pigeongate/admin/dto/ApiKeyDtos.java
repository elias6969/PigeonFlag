package com.pigeongate.admin.dto;

import com.pigeongate.domain.ApiKey;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public final class ApiKeyDtos {

    private ApiKeyDtos() {
    }

    public record CreateRequest(@NotBlank @Size(max = 120) String name) {
    }

    public record View(Long id, String name, String prefix, String last4,
                       OffsetDateTime createdAt, OffsetDateTime lastUsedAt, OffsetDateTime revokedAt) {

        public static View from(ApiKey k) {
            return new View(k.getId(), k.getName(), k.getKeyPrefix(), k.getKeyLast4(),
                    k.getCreatedAt(), k.getLastUsedAt(), k.getRevokedAt());
        }
    }

    /**
     * Returned exactly once when a key is created. The raw token value is not
     * stored anywhere on the server; if the user loses it they must rotate.
     */
    public record CreatedView(View key, String token) {
    }
}
