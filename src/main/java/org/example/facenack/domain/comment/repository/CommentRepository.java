package org.example.facenack.domain.comment.repository;

import org.example.facenack.domain.comment.entity.Comment;
import org.example.facenack.domain.comment.repository.projection.CommentProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    /**
     * 게시물의 댓글 목록. 오래된 순으로 내려준다.
     *
     * <p>{@code created_at} 대신 {@code comment_id} 로 정렬한다. AUTO_INCREMENT 라 작성 순서와
     * 일치하면서, 같은 초에 달린 댓글끼리도 순서가 흔들리지 않는다.
     *
     * <p>숨김(BLINDED) 댓글은 빠진다. 신고 누적으로 가려진 댓글이다.
     *
     * <p>인덱스: {@code idx_comment_post_status (post_id, status, comment_id)}.
     *
     * <p>페이지네이션은 두지 않았다. 댓글이 많아지면 커서 방식을 추가해야 한다.
     */
    @Query(value = """
            SELECT c.comment_id AS commentId,
                   c.member_id  AS memberId,
                   m.nickname   AS nickname,
                   c.content    AS content,
                   c.created_at AS createdAt
            FROM comment c
            JOIN member m ON m.member_id = c.member_id
            WHERE c.post_id = :postId AND c.status = 'PUBLIC'
            ORDER BY c.comment_id ASC
            """, nativeQuery = true)
    List<CommentProjection> findPublicCommentsByPostId(@Param("postId") Long postId);
}
