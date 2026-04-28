package com.pigeongate.admin;

import com.pigeongate.admin.dto.ApiKeyDtos;
import com.pigeongate.api.ApiException;
import com.pigeongate.domain.ApiKey;
import com.pigeongate.domain.ApiKeyRepository;
import com.pigeongate.domain.Environment;
import com.pigeongate.security.ApiKeyHasher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
@Transactional
public class ApiKeyService {

    private final ApiKeyRepository apiKeys;
    private final AdminAccess access;
    private final ApiKeyHasher hasher;

    public ApiKeyService(ApiKeyRepository apiKeys, AdminAccess access, ApiKeyHasher hasher) {
        this.apiKeys = apiKeys;
        this.access = access;
        this.hasher = hasher;
    }

    @Transactional(readOnly = true)
    public List<ApiKey> list(Long projectId, Long environmentId, Long userId) {
        Environment env = access.requireOwnedEnvironment(projectId, environmentId, userId);
        return apiKeys.findByEnvironmentIdOrderByCreatedAtDesc(env.getId());
    }

    public ApiKeyDtos.CreatedView create(Long projectId, Long environmentId,
                                         ApiKeyDtos.CreateRequest request, Long userId) {
        Environment env = access.requireOwnedEnvironment(projectId, environmentId, userId);

        ApiKeyHasher.GeneratedKey generated = hasher.generate();
        ApiKey key = new ApiKey();
        key.setEnvironment(env);
        key.setName(request.name());
        key.setKeyHash(generated.hash());
        key.setKeyPrefix(generated.prefix());
        key.setKeyLast4(generated.last4());
        ApiKey saved = apiKeys.save(key);

        return new ApiKeyDtos.CreatedView(ApiKeyDtos.View.from(saved), generated.raw());
    }

    public void revoke(Long projectId, Long environmentId, Long apiKeyId, Long userId) {
        Environment env = access.requireOwnedEnvironment(projectId, environmentId, userId);
        ApiKey key = apiKeys.findByIdAndEnvironmentId(apiKeyId, env.getId())
                .orElseThrow(() -> ApiException.notFound("API key not found"));
        if (key.getRevokedAt() == null) {
            key.setRevokedAt(OffsetDateTime.now());
        }
    }
}
