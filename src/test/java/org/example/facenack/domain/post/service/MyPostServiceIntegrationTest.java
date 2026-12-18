package org.example.facenack.domain.post.service;

import org.example.facenack.domain.member.entity.Member;
import org.example.facenack.domain.member.repository.MemberRepository;
import org.example.facenack.domain.post.dto.MyPostsResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MyPostServiceIntegrationTest {

    @Autowired
    private MyPostService myPostService;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void insertTestSnacks() {
        // snack 테이블은 Snack 엔티티 기준으로 생성되므로 NOT NULL 컬럼을 모두 채운다.
        insertSnack(1L, "초코버섯상");
        insertSnack(2L, "감자칩상");
    }

    private void insertSnack(Long snackId, String name) {
        jdbcTemplate.update("""
                INSERT INTO snack (snack_id, name, match_rule, snack_prompt, snack_image_url,
                                   mild_message, spicy_message, grade, created_at, updated_at)
                VALUES (?, ?, 'rule', 'prompt', '/snacks/test.jpg', 'mild', 'spicy', 'NORMAL',
                        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, snackId, name);
    }

    @Test
    void returnsOnlyOwnPublicPostsInDescendingPostIdOrderWithJoinedSnack() {
        Long memberId = memberRepository.saveAndFlush(new Member("owner01", "test-hash", "작성자")).getMemberId();
        Long otherMemberId = memberRepository.saveAndFlush(new Member("other01", "test-hash", "다른회원")).getMemberId();
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 15, 17, 14, 3);
        insertPost(10L, memberId, 2L, "PUBLIC", 3, 2, createdAt.plusDays(1));
        insertPost(30L, memberId, 1L, "PUBLIC", 128, 12, createdAt);
        insertPost(40L, otherMemberId, 1L, "PUBLIC", 0, 0, createdAt);
        insertPost(50L, memberId, 1L, "BLINDED", 0, 0, createdAt);

        MyPostsResponse response = myPostService.getMyPosts(memberId);

        assertThat(response.totalElements()).isEqualTo(2);
        assertThat(response.content()).extracting(MyPostsResponse.MyPostResponse::postId)
                .containsExactly(30L, 10L);
        assertThat(response.content().getFirst()).isEqualTo(new MyPostsResponse.MyPostResponse(
                30L, new MyPostsResponse.SnackResponse(1L, "초코버섯상"),
                "https://example.com/generation/30.png", 128, 12, createdAt));
        assertThat(response.content().getLast().snack())
                .isEqualTo(new MyPostsResponse.SnackResponse(2L, "감자칩상"));
    }

    @Test
    void returnsEmptyContentAndZeroTotalWhenNoOwnPublicPostsExist() {
        Long memberId = memberRepository.saveAndFlush(new Member("owner01", "test-hash", "작성자")).getMemberId();
        Long otherMemberId = memberRepository.saveAndFlush(new Member("other01", "test-hash", "다른회원")).getMemberId();
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 15, 17, 14, 3);
        insertPost(10L, memberId, 1L, "BLINDED", 0, 0, createdAt);
        insertPost(20L, otherMemberId, 1L, "PUBLIC", 0, 0, createdAt);

        MyPostsResponse response = myPostService.getMyPosts(memberId);

        assertThat(response.content()).isEmpty();
        assertThat(response.totalElements()).isZero();
    }

    private void insertPost(Long postId, Long memberId, Long snackId, String status,
                            int likeCount, int commentCount, LocalDateTime createdAt) {
        jdbcTemplate.update("""
                INSERT INTO post (post_id, member_id, snack_id, generation_id, result_image_url,
                                  like_count, comment_count, content, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, postId, memberId, snackId, postId, "https://example.com/generation/" + postId + ".png",
                likeCount, commentCount, "과자상 분석 결과", status, createdAt, createdAt);
    }
}
