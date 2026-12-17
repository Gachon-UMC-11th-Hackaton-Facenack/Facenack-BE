package org.example.facenack.domain.post.dto;

import org.example.facenack.domain.post.repository.projection.PostSummaryProjection;

import java.util.List;

/**
 * 커뮤니티 목록 응답 (와이어프레임 08).
 *
 * <p>{@code hasNext} 는 「더 보기」 버튼을 계속 보여줘도 되는지 판단하는 값이다.
 * 프론트가 {@code totalCount} 로 직접 계산하지 않아도 되도록 서버가 내려준다.
 */
public record PostListResponse(
        List<PostSummaryResponse> posts,
        long totalCount,
        boolean hasNext
) {

    /**
     * @param offset 이번 조회에 쓴 offset. 지금까지 받아 간 개수를 세는 데 쓴다.
     */
    public static PostListResponse of(List<PostSummaryProjection> rows, long totalCount, int offset) {
        List<PostSummaryResponse> posts = rows.stream()
                .map(PostSummaryResponse::from)
                .toList();
        return new PostListResponse(posts, totalCount, offset + posts.size() < totalCount);
    }
}
