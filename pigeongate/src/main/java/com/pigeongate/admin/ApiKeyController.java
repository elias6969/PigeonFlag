package com.pigeongate.admin;

import com.pigeongate.admin.dto.ApiKeyDtos;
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
@RequestMapping("/api/v1/admin/projects/{projectId}/environments/{environmentId}/api-keys")
@Tag(name = "API Keys", description = "Per-environment API keys used for evaluation.")
@SecurityRequirement(name = "BearerAuth")
public class ApiKeyController {

    private final ApiKeyService service;

    public ApiKeyController(ApiKeyService service) {
        this.service = service;
    }

    @GetMapping
    public List<ApiKeyDtos.View> list(@PathVariable Long projectId, @PathVariable Long environmentId) {
        return service.list(projectId, environmentId, CurrentUser.require().id())
                .stream().map(ApiKeyDtos.View::from).toList();
    }

    @PostMapping
    public ResponseEntity<ApiKeyDtos.CreatedView> create(@PathVariable Long projectId,
                                                         @PathVariable Long environmentId,
                                                         @Valid @RequestBody ApiKeyDtos.CreateRequest request) {
        ApiKeyDtos.CreatedView created = service.create(projectId, environmentId, request,
                CurrentUser.require().id());
        return ResponseEntity.status(201).body(created);
    }

    @DeleteMapping("/{apiKeyId}")
    public ResponseEntity<Void> revoke(@PathVariable Long projectId,
                                       @PathVariable Long environmentId,
                                       @PathVariable Long apiKeyId) {
        service.revoke(projectId, environmentId, apiKeyId, CurrentUser.require().id());
        return ResponseEntity.noContent().build();
    }
}
