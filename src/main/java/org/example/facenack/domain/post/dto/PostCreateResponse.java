package org.example.facenack.domain.post.dto;

/**
 * 게시글 작성 응답 (명세 4-1).
 *
 * <p>작성 직후 화면은 목록이나 상세로 넘어가므로 식별자만 돌려준다.
 */
public record PostCreateResponse(Long postId) {
}
