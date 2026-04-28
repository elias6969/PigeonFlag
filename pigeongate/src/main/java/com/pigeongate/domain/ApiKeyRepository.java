package com.pigeongate.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {

    List<ApiKey> findByEnvironmentIdOrderByCreatedAtDesc(Long environmentId);

    Optional<ApiKey> findByIdAndEnvironmentId(Long id, Long environmentId);

    Optional<ApiKey> findByKeyHash(String keyHash);
}
