package com.pigeongate.admin;

import com.pigeongate.admin.dto.FeatureFlagDtos;
import com.pigeongate.api.ApiException;
import com.pigeongate.domain.Environment;
import com.pigeongate.domain.FeatureFlag;
import com.pigeongate.domain.FeatureFlagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class FeatureFlagService {

    private final FeatureFlagRepository flags;
    private final AdminAccess access;

    public FeatureFlagService(FeatureFlagRepository flags, AdminAccess access) {
        this.flags = flags;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<FeatureFlag> list(Long projectId, Long environmentId, Long userId) {
        Environment env = access.requireOwnedEnvironment(projectId, environmentId, userId);
        return flags.findByEnvironmentIdOrderByCreatedAtDesc(env.getId());
    }

    public FeatureFlag create(Long projectId, Long environmentId,
                              FeatureFlagDtos.CreateRequest request, Long userId) {
        Environment env = access.requireOwnedEnvironment(projectId, environmentId, userId);
        if (flags.existsByEnvironmentIdAndFlagKey(env.getId(), request.flagKey())) {
            throw ApiException.conflict("A flag with this key already exists in this environment");
        }
        FeatureFlag flag = new FeatureFlag();
        flag.setEnvironment(env);
        flag.setFlagKey(request.flagKey());
        flag.setDescription(request.description());
        flag.setDefaultEnabled(request.defaultEnabled());
        flag.setRules(request.rules() == null ? new ArrayList<>() : new ArrayList<>(request.rules()));
        return flags.save(flag);
    }

    public FeatureFlag update(Long projectId, Long environmentId, Long flagId,
                              FeatureFlagDtos.UpdateRequest request, Long userId) {
        FeatureFlag flag = requireFlag(projectId, environmentId, flagId, userId);
        if (request.description() != null) {
            flag.setDescription(request.description());
        }
        if (request.defaultEnabled() != null) {
            flag.setDefaultEnabled(request.defaultEnabled());
        }
        if (request.rules() != null) {
            flag.setRules(new ArrayList<>(request.rules()));
        }
        if (request.archived() != null) {
            flag.setArchived(request.archived());
        }
        return flag;
    }

    public void delete(Long projectId, Long environmentId, Long flagId, Long userId) {
        FeatureFlag flag = requireFlag(projectId, environmentId, flagId, userId);
        flags.delete(flag);
    }

    private FeatureFlag requireFlag(Long projectId, Long environmentId, Long flagId, Long userId) {
        Environment env = access.requireOwnedEnvironment(projectId, environmentId, userId);
        return flags.findByIdAndEnvironmentId(flagId, env.getId())
                .orElseThrow(() -> ApiException.notFound("Flag not found"));
    }
}
