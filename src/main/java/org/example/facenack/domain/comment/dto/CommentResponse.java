package org.example.facenack.domain.comment.dto;

import org.example.facenack.domain.comment.repository.projection.CommentProjection;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 댓글 1건 (와이어프레임 09).
 *
 * <p>작성자 식별자는 내려주지 않고, 요청한 사용자가 작성자인지만 {@code isMine} 으로 알려준다.
 * 화면에 쓰이지 않는 값을 응답에 담을 이유가 없다.
 */
public record CommentResponse(
        Long commentId,
        String nickname,
        String content,
        boolean isMine,
        LocalDateTime createdAt
) {

    /**
     * @param viewerId 요청한 회원 식별자. 비로그인이면 {@code null} 이고 {@code isMine} 은 전부 false 가 된다
     */
    public static CommentResponse of(CommentProjection projection, Long viewerId) {
        return new CommentResponse(
                projection.getCommentId(),
                projection.getNickname(),
                projection.getContent(),
                Objects.equals(viewerId, projection.getMemberId()),
                projection.getCreatedAt()
        );
    }
}
