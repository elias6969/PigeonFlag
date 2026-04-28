package com.pigeongate.evaluate;

import com.pigeongate.domain.FeatureFlag;
import com.pigeongate.domain.FeatureFlagRepository;
import com.pigeongate.flag.EvaluationContext;
import com.pigeongate.flag.EvaluationResult;
import com.pigeongate.flag.FlagEvaluator;
import com.pigeongate.security.ApiKeyAuthenticationFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/api/v1/evaluate")
@Tag(name = "Evaluate", description = "Public flag evaluation API used by integrations.")
@SecurityRequirement(name = "ApiKeyAuth")
public class EvaluateController {

    private final FeatureFlagRepository flagRepository;
    private final FlagEvaluator evaluator;

    public EvaluateController(FeatureFlagRepository flagRepository, FlagEvaluator evaluator) {
        this.flagRepository = flagRepository;
        this.evaluator = evaluator;
    }

    @PostMapping
    @Operation(summary = "Evaluate a feature flag for a given context.")
    public ResponseEntity<EvaluateResponse> evaluate(@Valid @RequestBody EvaluateRequest request) {
        ApiKeyAuthenticationFilter.ApiKeyAuthentication auth =
                (ApiKeyAuthenticationFilter.ApiKeyAuthentication)
                        SecurityContextHolder.getContext().getAuthentication();

        Optional<FeatureFlag> flag = flagRepository.findByEnvironmentIdAndFlagKey(
                auth.getEnvironmentId(), request.flagKey());

        EvaluationContext context = new EvaluationContext(request.userId(), request.attributes());
        EvaluationResult result = flag.map(f -> evaluator.evaluate(f, context))
                .orElseGet(() -> new EvaluationResult(
                        request.flagKey(), false, EvaluationResult.Reason.FLAG_NOT_FOUND));

        return ResponseEntity.ok(EvaluateResponse.from(result, request.flagKey()));
    }
}
