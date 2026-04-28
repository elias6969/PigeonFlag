package com.pigeongate.admin;

import com.pigeongate.admin.dto.ProjectDtos;
import com.pigeongate.api.ApiException;
import com.pigeongate.api.Slugs;
import com.pigeongate.domain.Environment;
import com.pigeongate.domain.EnvironmentRepository;
import com.pigeongate.domain.Project;
import com.pigeongate.domain.ProjectRepository;
import com.pigeongate.domain.UserAccount;
import com.pigeongate.domain.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ProjectService {

    private static final List<String> DEFAULT_ENVIRONMENTS = List.of("development", "staging", "production");

    private final ProjectRepository projects;
    private final EnvironmentRepository environments;
    private final UserAccountRepository users;

    public ProjectService(ProjectRepository projects,
                          EnvironmentRepository environments,
                          UserAccountRepository users) {
        this.projects = projects;
        this.environments = environments;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<Project> listForUser(Long userId) {
        return projects.findByOwnerIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public Project getForUser(Long projectId, Long userId) {
        return projects.findByIdAndOwnerId(projectId, userId)
                .orElseThrow(() -> ApiException.notFound("Project not found"));
    }

    public Project create(ProjectDtos.CreateRequest request, Long userId) {
        UserAccount owner = users.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("User no longer exists"));

        String slug = uniqueSlug(Slugs.slugify(request.name()), userId);

        Project project = new Project();
        project.setOwner(owner);
        project.setName(request.name());
        project.setSlug(slug);
        project.setDescription(request.description());
        Project saved = projects.save(project);

        // Seed every project with the canonical three environments so the admin
        // UI is useful immediately and the user does not have to think about
        // bootstrapping.
        for (String envName : DEFAULT_ENVIRONMENTS) {
            Environment env = new Environment();
            env.setProject(saved);
            env.setName(envName);
            env.setSlug(envName);
            environments.save(env);
        }

        return saved;
    }

    public Project update(Long projectId, ProjectDtos.UpdateRequest request, Long userId) {
        Project project = getForUser(projectId, userId);
        if (request.name() != null && !request.name().isBlank()) {
            project.setName(request.name());
        }
        if (request.description() != null) {
            project.setDescription(request.description());
        }
        return project;
    }

    public void delete(Long projectId, Long userId) {
        Project project = getForUser(projectId, userId);
        projects.delete(project);
    }

    private String uniqueSlug(String base, Long userId) {
        String candidate = base.isEmpty() ? "project" : base;
        if (!projects.existsByOwnerIdAndSlug(userId, candidate)) {
            return candidate;
        }
        for (int i = 2; i < 1000; i++) {
            String suffixed = candidate + "-" + i;
            if (!projects.existsByOwnerIdAndSlug(userId, suffixed)) {
                return suffixed;
            }
        }
        throw ApiException.conflict("Could not generate a unique slug for this project");
    }
}
