package com.pigeongate.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FeatureFlagRepository extends JpaRepository<FeatureFlag, Long> {

    List<FeatureFlag> findByEnvironmentIdOrderByCreatedAtDesc(Long environmentId);

    Optional<FeatureFlag> findByIdAndEnvironmentId(Long id, Long environmentId);

    Optional<FeatureFlag> findByEnvironmentIdAndFlagKey(Long environmentId, String flagKey);

    boolean existsByEnvironmentIdAndFlagKey(Long environmentId, String flagKey);
}
