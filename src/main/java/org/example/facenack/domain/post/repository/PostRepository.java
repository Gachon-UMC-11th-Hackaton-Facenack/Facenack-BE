package org.example.facenack.domain.post.repository;

import org.example.facenack.domain.post.entity.Post;
import org.example.facenack.domain.post.repository.projection.MyPostProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PostRepository extends JpaRepository<Post, Long> {

    @Query(value = """
            SELECT post.post_id AS postId,
                   snack.snack_id AS snackId,
                   snack.name AS snackName,
                   post.result_image_url AS resultImageUrl,
                   post.like_count AS likeCount,
                   post.comment_count AS commentCount,
                   post.created_at AS createdAt
            FROM post
            JOIN snack ON post.snack_id = snack.snack_id
            WHERE post.member_id = :memberId
              AND post.status = 'PUBLIC'
            ORDER BY post.post_id DESC
            """, nativeQuery = true)
    List<MyPostProjection> findMyPublicPosts(@Param("memberId") Long memberId);
}
