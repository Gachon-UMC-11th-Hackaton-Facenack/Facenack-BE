package org.example.facenack.domain.generation.repository;

import org.example.facenack.domain.generation.entity.GenerationReason;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GenerationReasonRepository extends JpaRepository<GenerationReason, Long> {

    /**
     * 한 생성 결과의 이유를 저장된 순서대로 가져온다 (게시글 본문 조합용).
     *
     * <p>AUTO_INCREMENT 인 generation_reason_id 로 정렬하면 GenerationService 가
     * saveAll 로 넣은 순서가 그대로 유지된다.
     */
    @Query("""
            SELECT r FROM GenerationReason r
            WHERE r.generation.generationId = :generationId
            ORDER BY r.generationReasonId ASC
            """)
    List<GenerationReason> findByGenerationId(@Param("generationId") Long generationId);
}
