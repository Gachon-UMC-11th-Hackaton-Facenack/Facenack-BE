package org.example.facenack.domain.generation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.example.facenack.domain.snack.entity.Snack;
import org.example.facenack.global.entity.BaseEntity;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/** 닮은 과자 1·2·3위와 유사도. */
@Entity
@Table(name = "generation_ranking", uniqueConstraints = {
        @UniqueConstraint(name = "uk_generation_ranking_generation_ranking", columnNames = {"generation_id", "ranking"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GenerationRanking extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "generation_ranking_id")
    private Long generationRankingId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "generation_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Generation generation;

    /** 순위의 과자 (API 응답의 rankings[].snackId, name) */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "snack_id", nullable = false)
    private Snack snack;

    @Column(name = "ranking", nullable = false)
    private int ranking;

    /** 유사도 (%) */
    @Column(name = "similarity", nullable = false)
    private int similarity;

    public GenerationRanking(Generation generation, Snack snack, int ranking, int similarity) {
        this.generation = generation;
        this.snack = snack;
        this.ranking = ranking;
        this.similarity = similarity;
    }
}
