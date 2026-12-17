package org.example.facenack.domain.comment.dto;

/**
 * 댓글 작성 응답.
 *
 * <p>작성된 댓글 전체가 아니라 식별자만 내려준다. 닉네임까지 담으려면 회원 조회가 한 번 더 붙는데,
 * 09 화면은 작성 후 댓글 목록을 다시 불러오므로 그 값이 쓰이지 않는다.
 */
public record CommentCreateResponse(Long commentId) {
}
