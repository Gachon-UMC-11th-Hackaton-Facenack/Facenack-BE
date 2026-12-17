package org.example.facenack.domain.post.dto;

import org.example.facenack.domain.post.repository.projection.PostDetailProjection;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 게시물 상세 응답 (와이어프레임 09).
 *
 * <p>09 화면은 내 글과 남의 글에 모두 쓰인다. 하단 버튼이 삭제(내 글)와 신고(남의 글)로 갈리므로
 * {@code isMine} 을 내려준다. 하트가 칠해진 상태인지는 {@code isLiked} 로 구분한다.
 *
 * <p>로그인하지 않아도 볼 수 있는 화면이라 두 값 모두 비로그인에서는 {@code false} 다.
 */
public record PostDetailResponse(
        Long postId,
        Long snackId,
        String snackName,
        String nickname,
        String resultImageUrl,
        String content,
        int likeCount,
        int commentCount,
        boolean isLiked,
        boolean isMine,
        LocalDateTime createdAt
) {

    /**
     * @param viewerId 요청한 회원 식별자. 비로그인이면 {@code null}
     * @param isLiked  이미 좋아요를 눌렀는지. 별도 조회가 필요해 서비스에서 구해 넘긴다
     */
    public static PostDetailResponse of(PostDetailProjection projection, Long viewerId, boolean isLiked) {
        return new PostDetailResponse(
                projection.getPostId(),
                projection.getSnackId(),
                projection.getSnackName(),
                projection.getNickname(),
                projection.getResultImageUrl(),
                projection.getContent(),
                projection.getLikeCount(),
                projection.getCommentCount(),
                isLiked,
                Objects.equals(viewerId, projection.getMemberId()),
                projection.getCreatedAt()
        );
    }
}
