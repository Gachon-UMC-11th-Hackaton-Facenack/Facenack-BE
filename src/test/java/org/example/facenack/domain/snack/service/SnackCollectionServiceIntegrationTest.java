package org.example.facenack.domain.snack.service;

import org.example.facenack.domain.member.entity.Member;
import org.example.facenack.domain.member.repository.MemberRepository;
import org.example.facenack.domain.snack.dto.SnackCollectionResponse;
import org.example.facenack.domain.snack.entity.SnackGrade;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SnackCollectionServiceIntegrationTest {

    @Autowired
    private SnackCollectionService snackCollectionService;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void insertTestSnacks() {
        // 일부러 id 순서를 섞어 넣어서 정렬을 확인한다
        insertSnack(3L, "초코송이", "RARE");
        insertSnack(1L, "꼬깔콘", "NORMAL");
        insertSnack(4L, "질소", "BLANK");
        insertSnack(2L, "콘칩", "NORMAL");
    }

    @Test
    void returnsAllSnacksInSnackIdOrderWithLatestImageAndCounts() {
        Long memberId = saveMember("owner01", "주인");
        Long otherMemberId = saveMember("other01", "남");
        insertGeneration(10L, memberId, 1L, "/generations/old.jpg");
        insertGeneration(20L, memberId, 1L, "/generations/new.jpg");
        insertGeneration(30L, memberId, 3L, "/generations/rare.jpg");
        insertGeneration(40L, otherMemberId, 2L, "/generations/other.jpg");

        SnackCollectionResponse response = snackCollectionService.getSnackCollection(memberId);

        assertThat(response.snacks()).extracting(SnackCollectionResponse.SnackItem::snackId)
                .containsExactly(1L, 2L, 3L, 4L);
        assertThat(response.snacks().get(0)).isEqualTo(
                new SnackCollectionResponse.SnackItem(1L, "꼬깔콘", SnackGrade.NORMAL, true, "/generations/new.jpg"));
        assertThat(response.snacks().get(1)).isEqualTo(
                new SnackCollectionResponse.SnackItem(2L, "콘칩", SnackGrade.NORMAL, false, null));
        assertThat(response.snacks().get(2)).isEqualTo(
                new SnackCollectionResponse.SnackItem(3L, "초코송이", SnackGrade.RARE, true, "/generations/rare.jpg"));
        assertThat(response.snacks().get(3).collected()).isFalse();
        assertThat(response.collectedCount()).isEqualTo(2);
        assertThat(response.totalCount()).isEqualTo(4);
        assertThat(response.normalCount()).isEqualTo(2);
        assertThat(response.rareCount()).isEqualTo(2);
    }

    @Test
    void returnsNothingCollectedWhenMemberHasNoGenerations() {
        Long memberId = saveMember("empty01", "빈손");

        SnackCollectionResponse response = snackCollectionService.getSnackCollection(memberId);

        assertThat(response.snacks()).hasSize(4).noneMatch(SnackCollectionResponse.SnackItem::collected);
        assertThat(response.snacks()).allMatch(item -> item.resultImageUrl() == null);
        assertThat(response.collectedCount()).isZero();
    }

    @Test
    void throwsMember404WhenMemberDoesNotExist() {
        assertThatThrownBy(() -> snackCollectionService.getSnackCollection(999_999L))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getBaseCode())
                .isEqualTo(ErrorCode.MEMBER_NOT_FOUND);
    }

    private Long saveMember(String loginId, String nickname) {
        return memberRepository.saveAndFlush(new Member(loginId, "test-hash", nickname)).getMemberId();
    }

    private void insertSnack(Long snackId, String name, String grade) {
        jdbcTemplate.update("""
                INSERT INTO snack (snack_id, name, match_rule, snack_prompt, snack_image_url,
                                   mild_message, spicy_message, grade, created_at, updated_at)
                VALUES (?, ?, 'rule', 'prompt', '/snacks/test.jpg', 'mild', 'spicy', ?,
                        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, snackId, name, grade);
    }

    private void insertGeneration(Long generationId, Long memberId, Long snackId, String resultImageUrl) {
        jdbcTemplate.update("""
                INSERT INTO generation (generation_id, member_id, snack_id, result_image_url, created_at, updated_at)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, generationId, memberId, snackId, resultImageUrl);
    }
}
