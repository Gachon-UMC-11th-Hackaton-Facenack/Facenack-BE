package org.example.facenack.domain.comment.dto;

import org.example.facenack.domain.comment.repository.projection.CommentProjection;

import java.util.List;

/**
 * 댓글 목록 응답 (와이어프레임 09).
 *
 * <p>페이지네이션이 없다. 09 에 「더 보기」가 없어서 한 번에 전부 내려주고, {@code totalCount} 는
 * 「댓글 N」 표시에 쓴다. 댓글이 많이 쌓이면 다시 봐야 한다.
 */
public record CommentListResponse(
        List<CommentResponse> comments,
        int totalCount
) {

    public static CommentListResponse of(List<CommentProjection> rows, Long viewerId) {
        List<CommentResponse> comments = rows.stream()
                .map(row -> CommentResponse.of(row, viewerId))
                .toList();
        return new CommentListResponse(comments, comments.size());
    }
}
