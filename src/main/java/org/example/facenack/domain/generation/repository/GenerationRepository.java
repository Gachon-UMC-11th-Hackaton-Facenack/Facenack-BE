package org.example.facenack.domain.generation.repository;

import org.example.facenack.domain.generation.entity.Generation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GenerationRepository extends JpaRepository<Generation, Long> {

    /** 회원의 생성 기록 (1위 과자 + 결과 이미지). 최신순. 과자 도감에서 쓴다. */
    @Query("""
            select g.snack.snackId as snackId, g.resultImageUrl as resultImageUrl
            from Generation g
            where g.member.memberId = :memberId
            order by g.generationId desc
            """)
    List<CollectedSnack> findCollectedSnacks(@Param("memberId") Long memberId);

    interface CollectedSnack {
        Long getSnackId();

        String getResultImageUrl();
    }
}
