package org.example.facenack.domain.comment.repository.projection;

import java.time.LocalDateTime;

/**
 * 게시물 상세의 댓글 1건 (와이어프레임 09 ④).
 *
 * <p>{@code memberId} 는 화면에 표시하지 않고, 요청한 사용자가 작성자인지(isMine) 판단하는 데 쓴다.
 */
public interface CommentProjection {

    Long getCommentId();

    /** 작성자 식별자. isMine 판정용 */
    Long getMemberId();

    String getNickname();

    String getContent();

    LocalDateTime getCreatedAt();
}
