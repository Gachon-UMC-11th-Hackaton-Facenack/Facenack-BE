package org.example.facenack.domain.post.repository.projection;

import java.time.LocalDateTime;

/**
 * 커뮤니티 목록 카드 1개에 필요한 값 (와이어프레임 08).
 *
 * <p>본문(content)은 카드에 표시되지 않으므로 담지 않는다. 목록은 한 번에 9~12건을 내려주는데
 * 본문은 최대 1000자라 응답만 커지고 쓰이지 않는다.
 *
 * <p>Member·Snack 엔티티가 다른 담당 영역이라 연관관계 대신 네이티브 조인 + 인터페이스 프로젝션을
 * 쓴다. 게터 이름이 쿼리의 별칭(alias)과 1:1로 맞아야 매핑된다.
 */
public interface PostSummaryProjection {

    Long getPostId();

    /** 작성자 식별자. 화면에는 닉네임만 보이지만 응답의 writer 에 함께 담긴다. */
    Long getMemberId();

    Long getSnackId();

    /** 과자상 이름 (예: 초코버섯상) */
    String getSnackName();

    /** 작성자 닉네임 */
    String getNickname();

    /** AI 합성 이미지 URL */
    String getResultImageUrl();

    int getLikeCount();

    int getCommentCount();

    LocalDateTime getCreatedAt();
}
