package org.example.facenack.domain.post.repository.projection;

import java.time.LocalDateTime;

/**
 * 게시물 상세에 필요한 값 (와이어프레임 09).
 *
 * <p>{@code memberId} 는 화면에 표시하지 않지만, 요청한 사용자가 작성자인지(isMine) 판단해
 * 「신고」와 「삭제」 중 무엇을 보여줄지 정하는 데 쓴다.
 */
public interface PostDetailProjection {

    Long getPostId();

    /** 작성자 식별자. isMine 판정용 (응답에는 그대로 내보내지 않는다) */
    Long getMemberId();

    Long getSnackId();

    String getSnackName();

    String getNickname();

    String getResultImageUrl();

    /** 과자상이 뽑힌 이유 한 줄 */
    String getContent();

    int getLikeCount();

    int getCommentCount();

    LocalDateTime getCreatedAt();
}
