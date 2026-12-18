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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.example.facenack.domain.member.entity.Member;
import org.example.facenack.domain.snack.entity.Snack;
import org.example.facenack.global.entity.BaseEntity;

/** 얼굴 분석 + 이미지 생성 결과. 원본 얼굴 사진은 저장하지 않는다. */
@Entity
@Table(name = "generation")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Generation extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "generation_id")
    private Long generationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    /** 1위 과자 */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "snack_id", nullable = false)
    private Snack snack;

    @Column(name = "result_image_url", nullable = false, length = 500)
    private String resultImageUrl;

    public Generation(Member member, Snack snack, String resultImageUrl) {
        this.member = member;
        this.snack = snack;
        this.resultImageUrl = resultImageUrl;
    }
}
