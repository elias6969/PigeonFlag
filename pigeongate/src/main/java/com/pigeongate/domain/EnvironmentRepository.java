package com.pigeongate.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnvironmentRepository extends JpaRepository<Environment, Long> {

    List<Environment> findByProjectIdOrderByCreatedAtAsc(Long projectId);

    Optional<Environment> findByIdAndProjectId(Long id, Long projectId);

    boolean existsByProjectIdAndSlug(Long projectId, String slug);
}
