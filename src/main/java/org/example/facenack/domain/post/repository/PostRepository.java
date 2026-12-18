package org.example.facenack.domain.post.repository;

import org.example.facenack.domain.post.entity.Post;
import org.example.facenack.domain.post.entity.PostStatus;
import org.example.facenack.domain.post.repository.projection.MyPostProjection;
import org.example.facenack.domain.post.repository.projection.PostDetailProjection;
import org.example.facenack.domain.post.repository.projection.PostSummaryProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 커뮤니티 게시물 조회·집계.
 *
 * <p>Member·Snack 엔티티가 다른 담당 영역이라 연관관계를 걸지 않았다. 닉네임·과자상 이름이 필요한
 * 조회는 네이티브 조인 + 인터페이스 프로젝션으로 처리한다.
 *
 * <p>정렬 기준마다 메서드를 나눈 것은 의도적이다. 하나의 쿼리에서 ORDER BY 를 분기하면
 * 옵티마이저가 인덱스를 고르지 못한다.
 */
public interface PostRepository extends JpaRepository<Post, Long> {

    /**
     * 커뮤니티 목록 - 좋아요순 (기본 정렬).
     *
     * <p>좋아요 수가 같으면 최신 글이 앞에 온다. {@code post_id} 를 2차 정렬에 둔 것은 보기 좋으라고가
     * 아니라, 동점일 때 순서가 매번 달라지면 다음 페이지에서 같은 글이 또 나오거나 누락되기 때문이다.
     *
     * <p>인덱스: {@code idx_post_status_like_count (status, like_count, post_id)} 역방향 스캔.
     */
    @Query(value = """
            SELECT p.post_id          AS postId,
                   p.member_id        AS memberId,
                   p.snack_id         AS snackId,
                   s.name             AS snackName,
                   m.nickname         AS nickname,
                   p.result_image_url AS resultImageUrl,
                   p.like_count       AS likeCount,
                   p.comment_count    AS commentCount,
                   p.created_at       AS createdAt
            FROM post p
            JOIN member m ON m.member_id = p.member_id
            JOIN snack  s ON s.snack_id  = p.snack_id
            WHERE p.status = 'PUBLIC'
            ORDER BY p.like_count DESC, p.post_id DESC
            LIMIT :limit OFFSET :offset
            """, nativeQuery = true)
    List<PostSummaryProjection> findPublicPostsOrderByLikeCount(@Param("offset") int offset,
                                                                @Param("limit") int limit);

    /**
     * 커뮤니티 목록 - 최신순.
     *
     * <p>{@code post_id} 는 AUTO_INCREMENT 라 생성 순서와 일치하므로 {@code created_at} 대신 쓴다.
     * 같은 초에 올라온 글이 있어도 순서가 흔들리지 않는다.
     *
     * <p>인덱스: {@code idx_post_status_id (status, post_id)} 역방향 스캔.
     */
    @Query(value = """
            SELECT p.post_id          AS postId,
                   p.member_id        AS memberId,
                   p.snack_id         AS snackId,
                   s.name             AS snackName,
                   m.nickname         AS nickname,
                   p.result_image_url AS resultImageUrl,
                   p.like_count       AS likeCount,
                   p.comment_count    AS commentCount,
                   p.created_at       AS createdAt
            FROM post p
            JOIN member m ON m.member_id = p.member_id
            JOIN snack  s ON s.snack_id  = p.snack_id
            WHERE p.status = 'PUBLIC'
            ORDER BY p.post_id DESC
            LIMIT :limit OFFSET :offset
            """, nativeQuery = true)
    List<PostSummaryProjection> findPublicPostsOrderByLatest(@Param("offset") int offset,
                                                             @Param("limit") int limit);

    /** 목록 응답의 전체 개수. 「더 보기」를 더 눌러도 되는지 프론트가 판단하는 데 쓴다. */
    long countByStatus(PostStatus status);

    /**
     * 게시물의 노출 상태만 읽는다.
     *
     * <p>좋아요·댓글은 게시물이 있는지, 숨겨지지 않았는지만 확인하면 되므로 본문·이미지까지 들고 올
     * 필요가 없다. 상세 조회가 빈 결과일 때 사유(없는 글 / 숨겨진 글)를 가르는 데에도 쓴다.
     */
    @Query("SELECT p.status FROM Post p WHERE p.id = :postId")
    Optional<PostStatus> findStatusById(@Param("postId") Long postId);

    /**
     * 좋아요 수를 다시 읽는다.
     *
     * <p>좋아요 응답에 담을 값이다. 요청을 받기 전에 읽어 둔 값에 ±1 해서 내려주면, 그사이 다른
     * 사람이 누른 만큼 어긋난다. 증감이 끝난 뒤 DB 값을 그대로 가져온다.
     */
    @Query("SELECT p.likeCount FROM Post p WHERE p.id = :postId")
    Optional<Integer> findLikeCountById(@Param("postId") Long postId);

    /**
     * 게시물 상세 (와이어프레임 09).
     *
     * <p>숨김(BLINDED) 글은 조회되지 않는다. 빈 결과를 404 로 바꾸는 것은 서비스의 몫이다.
     * 신고로 가려진 글을 상세에서 어떻게 보여줄지는 아직 정해지지 않았고, 목록에서 빠지는 것과 같은
     * 기준을 적용해 둔 상태다.
     */
    @Query(value = """
            SELECT p.post_id          AS postId,
                   p.member_id        AS memberId,
                   p.snack_id         AS snackId,
                   s.name             AS snackName,
                   m.nickname         AS nickname,
                   p.result_image_url AS resultImageUrl,
                   p.content          AS content,
                   p.like_count       AS likeCount,
                   p.comment_count    AS commentCount,
                   p.created_at       AS createdAt
            FROM post p
            JOIN member m ON m.member_id = p.member_id
            JOIN snack  s ON s.snack_id  = p.snack_id
            WHERE p.post_id = :postId AND p.status = 'PUBLIC'
            """, nativeQuery = true)
    Optional<PostDetailProjection> findPublicDetailById(@Param("postId") Long postId);

    /**
     * 좋아요 수 증감.
     *
     * <p>엔티티 값을 읽어 +1 해서 저장하면, 두 요청이 같은 값을 읽은 뒤 각자 저장해 한 번이 사라진다.
     * DB 에서 직접 {@code like_count + 1} 하면 행 잠금이 걸려 유실되지 않는다.
     * 그래서 {@link Post#getLikeCount()} 는 {@code insertable·updatable = false} 로 막아 두었다.
     */
    @Modifying
    @Query(value = "UPDATE post SET like_count = like_count + 1 WHERE post_id = :postId", nativeQuery = true)
    int increaseLikeCount(@Param("postId") Long postId);

    /** {@code like_count > 0} 조건은 어떤 경로로든 음수가 되는 것을 막는 안전장치다. */
    @Modifying
    @Query(value = """
            UPDATE post SET like_count = like_count - 1
            WHERE post_id = :postId AND like_count > 0
            """, nativeQuery = true)
    int decreaseLikeCount(@Param("postId") Long postId);

    @Modifying
    @Query(value = "UPDATE post SET comment_count = comment_count + 1 WHERE post_id = :postId", nativeQuery = true)
    int increaseCommentCount(@Param("postId") Long postId);

    @Modifying
    @Query(value = """
            UPDATE post SET comment_count = comment_count - 1
            WHERE post_id = :postId AND comment_count > 0
            """, nativeQuery = true)
    int decreaseCommentCount(@Param("postId") Long postId);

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

    /**
     * 이 생성 결과로 쓴 게시물이 이미 있는지 (GEN409).
     *
     * <p>숨겨진 글도 포함한다. uk_post_generation 이 상태와 무관하게 걸려 있어
     * 숨겨졌다고 다시 쓸 수는 없다.
     */
    boolean existsByGenerationId(Long generationId);
}
