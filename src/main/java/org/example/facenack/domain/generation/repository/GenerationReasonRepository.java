package org.example.facenack.domain.generation.repository;

import org.example.facenack.domain.generation.entity.GenerationReason;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GenerationReasonRepository extends JpaRepository<GenerationReason, Long> {
}
