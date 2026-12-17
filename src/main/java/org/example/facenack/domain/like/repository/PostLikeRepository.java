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
     * 좋아요를 등록한다. 이미 눌러둔 상태라면 UNIQUE 제약에 걸려 예외가 난다.
     *
     * <p>호출하는 쪽에서 {@code DataIntegrityViolationException} 을 잡아 "이미 누름"으로 처리한다.
     * 게시물이 있는지는 서비스가 먼저 확인하므로, 여기서 날 수 있는 제약 위반은 좋아요 중복뿐이다.
     *
     * <p>"먼저 조회해서 없으면 INSERT" 만으로는 부족하다. 하트를 빠르게 두 번 누르면 두 요청이 모두
     * "아직 없음"을 보고 INSERT 를 시도한다. 마지막 방어선은 DB 의 UNIQUE 제약
     * ({@code uk_post_like_post_member}) 에 둔다.
     *
     * <p>{@code ON DUPLICATE KEY UPDATE} 로 중복을 삼키고 영향 행 수로 신규/중복을 가르는 방법은 쓰지
     * 않는다. Connector/J 는 기본값({@code useAffectedRows=false})에서 {@code CLIENT_FOUND_ROWS} 를
     * 켜기 때문에, 값이 바뀌지 않은 행도 1로 보고한다. 그러면 중복인데도 1이 돌아와 좋아요 수가 계속
     * 늘어난다. 로컬 MySQL 8.0 + Connector/J 26.10 에서 확인했다(기본값 1, {@code useAffectedRows=true} 0).
     * 접속 URL 옵션에 정확성을 기대는 방식이라 예외로 판단하도록 바꿨다.
     */
    @Modifying
    @Query(value = """
            INSERT INTO post_like (post_id, member_id, created_at, updated_at)
            VALUES (:postId, :memberId, NOW(6), NOW(6))
            """, nativeQuery = true)
    void insertLike(@Param("postId") Long postId, @Param("memberId") Long memberId);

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
