package com.pigeongate.admin;

import com.pigeongate.admin.dto.EnvironmentDtos;
import com.pigeongate.api.ApiException;
import com.pigeongate.api.Slugs;
import com.pigeongate.domain.Environment;
import com.pigeongate.domain.EnvironmentRepository;
import com.pigeongate.domain.Project;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EnvironmentService {

    private final EnvironmentRepository environments;
    private final AdminAccess access;

    public EnvironmentService(EnvironmentRepository environments, AdminAccess access) {
        this.environments = environments;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<Environment> list(Long projectId, Long userId) {
        Project project = access.requireOwnedProject(projectId, userId);
        return environments.findByProjectIdOrderByCreatedAtAsc(project.getId());
    }

    public Environment create(Long projectId, EnvironmentDtos.CreateRequest request, Long userId) {
        Project project = access.requireOwnedProject(projectId, userId);

        String slug = Slugs.slugify(request.name());
        if (slug.isEmpty()) {
            throw ApiException.badRequest("Environment name produced an empty slug");
        }
        if (environments.existsByProjectIdAndSlug(project.getId(), slug)) {
            throw ApiException.conflict("An environment with this name already exists");
        }

        Environment env = new Environment();
        env.setProject(project);
        env.setName(request.name());
        env.setSlug(slug);
        return environments.save(env);
    }

    public void delete(Long projectId, Long environmentId, Long userId) {
        Environment env = access.requireOwnedEnvironment(projectId, environmentId, userId);
        environments.delete(env);
    }
}
