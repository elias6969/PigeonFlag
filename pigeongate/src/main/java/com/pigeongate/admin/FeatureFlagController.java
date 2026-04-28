package com.pigeongate.admin;

import com.pigeongate.admin.dto.FeatureFlagDtos;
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
@RequestMapping("/api/v1/admin/projects/{projectId}/environments/{environmentId}/flags")
@Tag(name = "Feature Flags", description = "Create, update, and archive feature flags.")
@SecurityRequirement(name = "BearerAuth")
public class FeatureFlagController {

    private final FeatureFlagService service;

    public FeatureFlagController(FeatureFlagService service) {
        this.service = service;
    }

    @GetMapping
    public List<FeatureFlagDtos.View> list(@PathVariable Long projectId, @PathVariable Long environmentId) {
        return service.list(projectId, environmentId, CurrentUser.require().id())
                .stream().map(FeatureFlagDtos.View::from).toList();
    }

    @PostMapping
    public ResponseEntity<FeatureFlagDtos.View> create(@PathVariable Long projectId,
                                                       @PathVariable Long environmentId,
                                                       @Valid @RequestBody FeatureFlagDtos.CreateRequest request) {
        FeatureFlagDtos.View view = FeatureFlagDtos.View.from(
                service.create(projectId, environmentId, request, CurrentUser.require().id()));
        return ResponseEntity.status(201).body(view);
    }

    @PatchMapping("/{flagId}")
    public FeatureFlagDtos.View update(@PathVariable Long projectId,
                                       @PathVariable Long environmentId,
                                       @PathVariable Long flagId,
                                       @Valid @RequestBody FeatureFlagDtos.UpdateRequest request) {
        return FeatureFlagDtos.View.from(
                service.update(projectId, environmentId, flagId, request, CurrentUser.require().id()));
    }

    @DeleteMapping("/{flagId}")
    public ResponseEntity<Void> delete(@PathVariable Long projectId,
                                       @PathVariable Long environmentId,
                                       @PathVariable Long flagId) {
        service.delete(projectId, environmentId, flagId, CurrentUser.require().id());
        return ResponseEntity.noContent().build();
    }
}
