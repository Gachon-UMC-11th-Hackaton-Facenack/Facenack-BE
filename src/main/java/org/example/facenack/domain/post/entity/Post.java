package org.example.facenack.domain.post.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.example.facenack.global.entity.BaseEntity;

/**
 * 커뮤니티 게시물.
 *
 * <p>member, snack, generation 은 다른 담당자의 도메인이라 연관관계를 걸지 않고
 * 식별자(Long)만 보관한다. 작성자 닉네임·과자 이름이 필요한 조회는 네이티브 조인 쿼리로 처리한다.
 */
@Entity
@Getter
@Table(name = "post")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Post extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "post_id")
    private Long id;

    @Column(name = "member_id", nullable = false, updatable = false)
    private Long memberId;

    @Column(name = "snack_id", nullable = false, updatable = false)
    private Long snackId;

    /** 생성 결과 ID. 결과 1개당 게시물 1개 (DB UNIQUE 제약으로 보장, GEN409) */
    @Column(name = "generation_id", nullable = false, updatable = false)
    private Long generationId;

    @Column(name = "result_image_url", nullable = false, updatable = false, length = 500)
    private String resultImageUrl;

    /**
     * 좋아요 수.
     *
     * <p>insertable·updatable = false 로 막아 둔 것은 의도적이다.
     * 엔티티 값을 바꿔 저장하면 동시 요청에서 증감이 유실되므로,
     * 반드시 PostRepository 의 UPDATE 쿼리로만 증감한다.
     * INSERT 시에는 DB 의 DEFAULT 0 이 적용된다.
     */
    @Column(name = "like_count", nullable = false, insertable = false, updatable = false)
    private int likeCount;

    /** 댓글 수. likeCount 와 동일하게 UPDATE 쿼리로만 증감한다. */
    @Column(name = "comment_count", nullable = false, insertable = false, updatable = false)
    private int commentCount;

    /** 과자상이 뽑힌 이유. 사용자 입력이 아니라 generation 에서 복사해 온다. */
    @Column(name = "content", nullable = false, length = 1000)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PostStatus status;

    @Builder
    private Post(Long memberId, Long snackId, Long generationId, String resultImageUrl, String content) {
        this.memberId = memberId;
        this.snackId = snackId;
        this.generationId = generationId;
        this.resultImageUrl = resultImageUrl;
        this.content = content;
        this.status = PostStatus.PUBLIC;
    }

    /** 신고 누적으로 숨긴다. 신고 도메인에서 이 메서드를 통해서만 호출한다. */
    public void blind() {
        this.status = PostStatus.BLINDED;
    }

    public boolean isOwnedBy(Long memberId) {
        return this.memberId.equals(memberId);
    }
}
