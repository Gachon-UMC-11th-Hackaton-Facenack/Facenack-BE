package org.example.facenack.domain.like.repository;

import org.example.facenack.domain.like.entity.PostLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    /**
     * 좋아요를 등록한다. 이미 누른 상태라면 아무 일도 일어나지 않고, 에러도 내지 않는다.
     *
     * <p>둘 중 어느 쪽이었는지는 반환값으로 알 수 있다.
     * <ul>
     *   <li>1 : 이번에 새로 눌렀다 → {@code post.like_count} 를 +1 한다.</li>
     *   <li>0 : 이미 눌러둔 상태였다 → 아무것도 하지 않는다.</li>
     * </ul>
     *
     * <p>"먼저 조회해서 없으면 INSERT" 하는 방식은 쓰지 않았다. 하트를 빠르게 두 번 누르면 두 요청이
     * 모두 "아직 없음"을 보고 INSERT 를 시도해 한쪽이 에러로 떨어진다.
     * UNIQUE 제약({@code uk_post_like_post_member})에 맡기면 DB 가 한 번만 통과시킨다.
     *
     * <p>{@code INSERT IGNORE} 를 쓰지 않은 이유: 그쪽은 중복뿐 아니라 존재하지 않는 게시물에 눌렀을
     * 때도 에러 대신 0 을 돌려준다. 그러면 "이미 눌렀음"과 구분할 수 없다.
     * {@code ON DUPLICATE KEY UPDATE} 는 중복만 넘기고 나머지는 예외로 던진다.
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

    /** 상세 조회에서 "내가 누른 좋아요인지"(liked) 를 채울 때 쓴다. */
    boolean existsByPostIdAndMemberId(Long postId, Long memberId);

    /**
     * 주어진 게시물 중 이 회원이 좋아요를 누른 것들의 식별자를 돌려준다.
     *
     * <p>목록 응답에도 {@code liked} 가 들어간다. 게시물마다 {@link #existsByPostIdAndMemberId} 를
     * 부르면 한 화면에 9~12번 질의가 나가므로, 한 번에 모아서 묻고 결과를 Set 으로 들고 쓴다.
     *
     * <p>인덱스: {@code uk_post_like_post_member (post_id, member_id)}.
     * 비로그인 조회에서는 아예 호출하지 않는다. 빈 목록을 IN 에 넣으면 문법 오류가 난다.
     */
    @Query(value = """
            SELECT post_id
            FROM post_like
            WHERE member_id = :memberId AND post_id IN (:postIds)
            """, nativeQuery = true)
    List<Long> findLikedPostIds(@Param("memberId") Long memberId,
                                @Param("postIds") Collection<Long> postIds);
}
