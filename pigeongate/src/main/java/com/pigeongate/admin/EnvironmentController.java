package com.pigeongate.admin;

import com.pigeongate.admin.dto.EnvironmentDtos;
import com.pigeongate.security.CurrentUser;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/projects/{projectId}/environments")
@Tag(name = "Environments", description = "Manage environments under a project.")
@SecurityRequirement(name = "BearerAuth")
public class EnvironmentController {

    private final EnvironmentService service;

    public EnvironmentController(EnvironmentService service) {
        this.service = service;
    }

    @GetMapping
    public List<EnvironmentDtos.View> list(@PathVariable Long projectId) {
        return service.list(projectId, CurrentUser.require().id())
                .stream().map(EnvironmentDtos.View::from).toList();
    }

    @PostMapping
    public ResponseEntity<EnvironmentDtos.View> create(@PathVariable Long projectId,
                                                       @Valid @RequestBody EnvironmentDtos.CreateRequest request) {
        EnvironmentDtos.View view = EnvironmentDtos.View.from(
                service.create(projectId, request, CurrentUser.require().id()));
        return ResponseEntity.status(201).body(view);
    }

    @DeleteMapping("/{environmentId}")
    public ResponseEntity<Void> delete(@PathVariable Long projectId, @PathVariable Long environmentId) {
        service.delete(projectId, environmentId, CurrentUser.require().id());
        return ResponseEntity.noContent().build();
    }
}
