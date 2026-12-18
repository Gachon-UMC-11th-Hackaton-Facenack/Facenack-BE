package org.example.facenack.domain.post.dto;

import org.example.facenack.domain.post.repository.projection.PostSummaryProjection;

import java.util.List;
import java.util.Set;

/**
 * 커뮤니티 목록 응답 (명세 4-2).
 *
 * <p>공통 페이지네이션 형식({@code content}, {@code offset}, {@code limit},
 * {@code totalElements}, {@code hasNext})을 따른다.
 *
 * <p>{@code hasNext} 는 08 의 "더 없으면 「더 보기」 숨김"에 쓴다. 프론트가 직접 계산하지 않아도 되도록
 * 서버가 내려준다.
 */
public record PostListResponse(
        List<PostSummaryResponse> content,
        int offset,
        int limit,
        long totalElements,
        boolean hasNext
) {

    /**
     * @param likedPostIds 요청한 회원이 좋아요를 누른 게시물 식별자. 비로그인이면 빈 집합
     */
    public static PostListResponse of(List<PostSummaryProjection> rows,
                                      Set<Long> likedPostIds,
                                      long totalElements,
                                      int offset,
                                      int limit) {
        List<PostSummaryResponse> content = rows.stream()
                .map(row -> PostSummaryResponse.of(row, likedPostIds.contains(row.getPostId())))
                .toList();
        return new PostListResponse(content, offset, limit, totalElements,
                offset + content.size() < totalElements);
    }
}
