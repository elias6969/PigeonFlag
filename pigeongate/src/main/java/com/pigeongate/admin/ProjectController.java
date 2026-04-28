package com.pigeongate.admin;

import com.pigeongate.admin.dto.ProjectDtos;
import com.pigeongate.security.CurrentUser;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/projects")
@Tag(name = "Projects", description = "Manage projects owned by the authenticated user.")
@SecurityRequirement(name = "BearerAuth")
public class ProjectController {

    private final ProjectService service;

    public ProjectController(ProjectService service) {
        this.service = service;
    }

    @GetMapping
    public List<ProjectDtos.View> list() {
        return service.listForUser(CurrentUser.require().id())
                .stream().map(ProjectDtos.View::from).toList();
    }

    @PostMapping
    public ResponseEntity<ProjectDtos.View> create(@Valid @RequestBody ProjectDtos.CreateRequest request) {
        ProjectDtos.View view = ProjectDtos.View.from(service.create(request, CurrentUser.require().id()));
        return ResponseEntity.status(201).body(view);
    }

    @GetMapping("/{projectId}")
    public ProjectDtos.View get(@PathVariable Long projectId) {
        return ProjectDtos.View.from(service.getForUser(projectId, CurrentUser.require().id()));
    }

    @PatchMapping("/{projectId}")
    public ProjectDtos.View update(@PathVariable Long projectId,
                                   @Valid @RequestBody ProjectDtos.UpdateRequest request) {
        return ProjectDtos.View.from(service.update(projectId, request, CurrentUser.require().id()));
    }

    @DeleteMapping("/{projectId}")
    public ResponseEntity<Void> delete(@PathVariable Long projectId) {
        service.delete(projectId, CurrentUser.require().id());
        return ResponseEntity.noContent().build();
    }
}
