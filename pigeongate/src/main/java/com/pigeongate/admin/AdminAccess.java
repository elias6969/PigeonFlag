package com.pigeongate.admin;

import com.pigeongate.api.ApiException;
import com.pigeongate.domain.Environment;
import com.pigeongate.domain.EnvironmentRepository;
import com.pigeongate.domain.Project;
import com.pigeongate.domain.ProjectRepository;
import org.springframework.stereotype.Component;

/**
 * Loads admin resources by id while enforcing ownership: a user can only
 * touch their own projects and (transitively) environments. Centralising the
 * checks here keeps controllers readable and avoids accidental holes.
 */
@Component
public class AdminAccess {

    private final ProjectRepository projects;
    private final EnvironmentRepository environments;

    public AdminAccess(ProjectRepository projects, EnvironmentRepository environments) {
        this.projects = projects;
        this.environments = environments;
    }

    public Project requireOwnedProject(Long projectId, Long userId) {
        return projects.findByIdAndOwnerId(projectId, userId)
                .orElseThrow(() -> ApiException.notFound("Project not found"));
    }

    public Environment requireOwnedEnvironment(Long projectId, Long environmentId, Long userId) {
        Project project = requireOwnedProject(projectId, userId);
        return environments.findByIdAndProjectId(environmentId, project.getId())
                .orElseThrow(() -> ApiException.notFound("Environment not found"));
    }
}
