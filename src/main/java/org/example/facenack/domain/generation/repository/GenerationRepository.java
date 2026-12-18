package org.example.facenack.domain.generation.repository;

import org.example.facenack.domain.generation.entity.Generation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GenerationRepository extends JpaRepository<Generation, Long> {
}
