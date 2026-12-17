package org.example.facenack.domain.like.repository;

import org.example.facenack.domain.like.entity.PostLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    /**
     * 좋아요를 멱등하게 등록한다.
     *
     * <p>반환값이 호출부의 분기 기준이다.
     * <ul>
     *   <li>1 : 새로 등록됨 → {@code post.like_count} 를 +1 해야 한다.</li>
     *   <li>0 : 이미 눌러둔 상태 → 아무것도 하지 않는다. (중복 요청을 에러로 보지 않는다)</li>
     * </ul>
     *
     * <p>중복은 {@code uk_post_like_post_member} UNIQUE 제약이 막는다. 조회 후 INSERT 하는 방식은
     * 두 요청이 동시에 들어오면 둘 다 "없음"을 보고 INSERT 를 시도하므로 안전하지 않다.
     *
     * <p>{@code INSERT IGNORE} 를 쓰지 않은 이유: 그쪽은 중복뿐 아니라 FK 위반까지 경고로 낮춰
     * 존재하지 않는 게시물에 좋아요를 눌러도 0 을 돌려준다. 그러면 "이미 눌렀음"과 구분할 수 없다.
     * {@code ON DUPLICATE KEY UPDATE} 는 중복만 흡수하고 FK 위반은 그대로 예외로 던진다.
     * (로컬 MySQL 8.0 에서 확인: 중복 0, 신규 1, 없는 게시물 ERROR 1452)
     */
    @Modifying
    @Query(value = """
            INSERT INTO post_like (post_id, member_id, created_at, updated_at)
            VALUES (:postId, :memberId, NOW(6), NOW(6))
            ON DUPLICATE KEY UPDATE post_id = post_id
            """, nativeQuery = true)
    int insertIgnoringDuplicate(@Param("postId") Long postId, @Param("memberId") Long memberId);

    /**
     * 좋아요를 취소한다.
     *
     * <p>1 = 실제로 지워짐 → {@code post.like_count} 를 -1 해야 한다.
     * 0 = 원래 누른 적이 없음 → 아무것도 하지 않는다.
     */
    @Modifying
    @Query(value = """
            DELETE FROM post_like
            WHERE post_id = :postId AND member_id = :memberId
            """, nativeQuery = true)
    int deleteLike(@Param("postId") Long postId, @Param("memberId") Long memberId);

    /** 상세 조회에서 "내가 누른 좋아요인지"(isLiked) 를 채울 때 쓴다. */
    boolean existsByPostIdAndMemberId(Long postId, Long memberId);
}
