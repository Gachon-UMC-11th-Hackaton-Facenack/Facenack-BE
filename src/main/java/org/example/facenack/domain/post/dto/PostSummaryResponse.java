package org.example.facenack.domain.post.dto;

import org.example.facenack.domain.post.repository.projection.PostSummaryProjection;

import java.time.LocalDateTime;

/**
 * 커뮤니티 목록 카드 1개 (명세 4-2, 와이어프레임 08).
 *
 * <p>본문(content)은 카드에 표시되지 않아 담지 않는다. 상세(4-3)에만 있다.
 */
public record PostSummaryResponse(
        Long postId,
        WriterResponse writer,
        SnackResponse snack,
        String resultImageUrl,
        int likeCount,
        int commentCount,
        boolean liked,
        LocalDateTime createdAt
) {

    /**
     * @param liked 요청한 회원이 좋아요를 눌렀는지. 비로그인이면 전부 false
     */
    public static PostSummaryResponse of(PostSummaryProjection projection, boolean liked) {
        return new PostSummaryResponse(
                projection.getPostId(),
                new WriterResponse(projection.getMemberId(), projection.getNickname()),
                new SnackResponse(projection.getSnackId(), projection.getSnackName()),
                projection.getResultImageUrl(),
                projection.getLikeCount(),
                projection.getCommentCount(),
                liked,
                projection.getCreatedAt()
        );
    }
}
