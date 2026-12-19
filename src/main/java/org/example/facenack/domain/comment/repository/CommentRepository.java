package org.example.facenack.domain.comment.repository;

import jakarta.persistence.LockModeType;
import org.example.facenack.domain.comment.entity.Comment;
import org.example.facenack.domain.comment.repository.projection.CommentProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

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

    /**
     * 삭제하려는 댓글을 행 잠금과 함께 읽는다.
     *
     * <p>잠그지 않으면 신고와 삭제가 겹칠 때 {@code post.comment_count} 가 두 번 깎인다.
     * 삭제가 상태를 PUBLIC 으로 읽은 뒤, 신고 쪽이 가리면서 한 번 깎고, 삭제가 또 한 번 깎는 순서다.
     * 읽은 값이 그사이 뒤집히는 것이 문제이므로, 읽는 시점부터 잠가 두 작업을 줄 세운다.
     *
     * <p>신고 쪽도 같은 행을 {@code PESSIMISTIC_WRITE} 로 잡는다(ReportService). 한쪽만 잠그면
     * 효과가 없어서, 양쪽이 같은 잠금을 써야 한다.
     *
     * <p>잠금 순서는 댓글 → 게시물로 양쪽이 같다. 서로 반대로 잡으면 교착이 생긴다.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Comment c WHERE c.id = :commentId")
    Optional<Comment> findByIdForUpdate(@Param("commentId") Long commentId);
}
