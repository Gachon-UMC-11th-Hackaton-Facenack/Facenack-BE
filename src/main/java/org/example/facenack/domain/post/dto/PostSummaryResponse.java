package org.example.facenack.domain.post.dto;

import org.example.facenack.domain.post.repository.projection.PostSummaryProjection;

/**
 * 커뮤니티 목록 카드 1개 (와이어프레임 08).
 *
 * <p>본문(content)은 카드에 표시되지 않아 담지 않는다. 자세한 이유는
 * {@link PostSummaryProjection} 주석 참고.
 */
public record PostSummaryResponse(
        Long postId,
        Long snackId,
        String snackName,
        String nickname,
        String resultImageUrl,
        int likeCount,
        int commentCount
) {

    public static PostSummaryResponse from(PostSummaryProjection projection) {
        return new PostSummaryResponse(
                projection.getPostId(),
                projection.getSnackId(),
                projection.getSnackName(),
                projection.getNickname(),
                projection.getResultImageUrl(),
                projection.getLikeCount(),
                projection.getCommentCount()
        );
    }
}
