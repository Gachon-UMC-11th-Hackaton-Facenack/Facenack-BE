package org.example.facenack.domain.generation.repository;

import org.example.facenack.domain.generation.entity.GenerationRanking;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GenerationRankingRepository extends JpaRepository<GenerationRanking, Long> {
}
