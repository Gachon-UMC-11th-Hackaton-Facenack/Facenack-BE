package org.example.facenack.domain.report;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.example.facenack.domain.comment.entity.Comment;
import org.example.facenack.domain.comment.entity.CommentStatus;
import org.example.facenack.domain.member.entity.Member;
import org.example.facenack.domain.member.repository.MemberRepository;
import org.example.facenack.domain.post.entity.Post;
import org.example.facenack.domain.post.entity.PostStatus;
import org.example.facenack.domain.report.entity.CommentReport;
import org.example.facenack.domain.report.entity.PostReport;
import org.example.facenack.domain.report.entity.ReportReason;
import org.example.facenack.domain.report.repository.CommentReportRepository;
import org.example.facenack.domain.report.repository.PostReportRepository;
import org.example.facenack.global.security.JwtTokenProvider;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional(isolation = Isolation.READ_COMMITTED)
class ReportIntegrationTest {

    private static final String VALID_BODY = "{\"reason\":\"UNAUTHORIZED_FACE\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private PostReportRepository postReportRepository;

    @Autowired
    private CommentReportRepository commentReportRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @ParameterizedTest
    @ValueSource(strings = {"posts", "comments"})
    void reportCreatesRecordAndReturnsItsId(String type) throws Exception {
        ReportTarget target = createTarget(type);

        MvcResult result = mockMvc.perform(post(target.path())
                        .header("Authorization", bearer(target.reporterId()))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isSuccess").value(true))
                .andExpect(jsonPath("$.code").value("COMMON201"))
                .andExpect(jsonPath("$.data.reportId").isNumber())
                .andReturn();

        Number reportId = JsonPath.read(result.getResponse().getContentAsString(), "$.data.reportId");
        if (target.isComment()) {
            CommentReport report = commentReportRepository.findById(reportId.longValue()).orElseThrow();
            assertThat(report.getCommentId()).isEqualTo(target.id());
            assertThat(report.getMemberId()).isEqualTo(target.reporterId());
            assertThat(report.getReason()).isEqualTo(ReportReason.UNAUTHORIZED_FACE);
        } else {
            PostReport report = postReportRepository.findById(reportId.longValue()).orElseThrow();
            assertThat(report.getPostId()).isEqualTo(target.id());
            assertThat(report.getMemberId()).isEqualTo(target.reporterId());
            assertThat(report.getReason()).isEqualTo(ReportReason.UNAUTHORIZED_FACE);
        }
        assertThat(reportCount(target)).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"posts", "comments"})
    void reportRejectsOwnTarget(String type) throws Exception {
        ReportTarget target = createTarget(type);

        mockMvc.perform(post(target.path()).header("Authorization", bearer(target.ownerId()))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(target.isComment() ? "COMMENT403" : "POST403"));

        assertThat(reportCount(target)).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"posts", "comments"})
    void reportRejectsDuplicateWithoutCreatingAnotherRecord(String type) throws Exception {
        ReportTarget target = createTarget(type);
        submitReport(target, target.reporterId());

        mockMvc.perform(post(target.path()).header("Authorization", bearer(target.reporterId()))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REPORT409"))
                .andExpect(jsonPath("$.message").value("이미 신고한 대상입니다."));

        assertThat(reportCount(target)).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"posts", "comments"})
    void reportRejectsMissingTarget(String type) throws Exception {
        ReportTarget target = createTarget(type);

        mockMvc.perform(post("/api/" + type + "/999999/reports")
                        .header("Authorization", bearer(target.reporterId()))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(target.isComment() ? "COMMENT404" : "POST404"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"posts", "comments"})
    void ninthReportStaysPublicAndTenthReportBlindsWithoutBlockingFurtherReports(String type) throws Exception {
        ReportTarget target = createTarget(type);
        for (int index = 0; index < 8; index++) {
            Long memberId = saveMember("seed" + index, "신고자" + index);
            if (target.isComment()) {
                commentReportRepository.saveAndFlush(CommentReport.builder().commentId(target.id())
                        .memberId(memberId).reason(ReportReason.SPAM).build());
            } else {
                postReportRepository.saveAndFlush(PostReport.builder().postId(target.id())
                        .memberId(memberId).reason(ReportReason.SPAM).build());
            }
        }

        submitReport(target, target.reporterId());
        assertThat(reportCount(target)).isEqualTo(9);
        assertTargetStatus(target, false);
        assertThat(entityManager.find(Post.class, 100L).getCommentCount()).isEqualTo(7);

        submitReport(target, saveMember("tenth01", "열번째"));
        assertThat(reportCount(target)).isEqualTo(10);
        assertTargetStatus(target, true);
        assertThat(entityManager.find(Post.class, 100L).getCommentCount()).isEqualTo(target.isComment() ? 6 : 7);

        submitReport(target, saveMember("eleventh01", "열한번째"));
        assertThat(reportCount(target)).isEqualTo(11);
        assertTargetStatus(target, true);
        assertThat(entityManager.find(Post.class, 100L).getCommentCount()).isEqualTo(target.isComment() ? 6 : 7);
    }

    @ParameterizedTest
    @MethodSource("invalidReasons")
    void reportRejectsInvalidReasonAsValidationError(String type, String body) throws Exception {
        ReportTarget target = createTarget(type);

        mockMvc.perform(post(target.path()).header("Authorization", bearer(target.reporterId()))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_1"));

        assertThat(reportCount(target)).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"posts", "comments"})
    void reportRequiresAuthentication(String type) throws Exception {
        mockMvc.perform(post("/api/" + type + "/1/reports")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("COMMON401"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"posts", "comments"})
    void reportRejectsInvalidPathVariableType(String type) throws Exception {
        mockMvc.perform(post("/api/" + type + "/invalid-id/reports")
                        .header("Authorization", bearer(1L))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_2"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"posts", "comments"})
    void reportRejectsMalformedJson(String type) throws Exception {
        mockMvc.perform(post("/api/" + type + "/1/reports")
                        .header("Authorization", bearer(1L))
                        .contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_4"));
    }

    private ReportTarget createTarget(String type) {
        Long ownerId = saveMember("owner01", "작성자");
        Long reporterId = saveMember("reporter01", "신고자");
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        jdbcTemplate.update("""
                INSERT INTO post (post_id, member_id, snack_id, generation_id, result_image_url,
                                  like_count, comment_count, content, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, 100L, ownerId, 1L, 100L, "https://example.com/result.png", 0, 7,
                "과자상 분석 결과", "PUBLIC", now, now);
        if (type.equals("comments")) {
            jdbcTemplate.update("""
                    INSERT INTO comment (comment_id, post_id, member_id, content, status, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, 200L, 100L, ownerId, "댓글 내용", "PUBLIC", now, now);
        }
        return new ReportTarget(type, type.equals("comments") ? 200L : 100L, ownerId, reporterId);
    }

    private Long saveMember(String loginId, String nickname) {
        return memberRepository.saveAndFlush(new Member(loginId, "test-hash", nickname)).getMemberId();
    }

    private void submitReport(ReportTarget target, Long memberId) throws Exception {
        mockMvc.perform(post(target.path()).header("Authorization", bearer(memberId))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("COMMON201"))
                .andExpect(jsonPath("$.data.reportId").isNumber());
    }

    private String bearer(Long memberId) {
        return "Bearer " + jwtTokenProvider.createAccessToken(memberId);
    }

    private long reportCount(ReportTarget target) {
        return target.isComment() ? commentReportRepository.countByCommentId(target.id())
                : postReportRepository.countByPostId(target.id());
    }

    private void assertTargetStatus(ReportTarget target, boolean blinded) {
        entityManager.flush();
        entityManager.clear();
        if (target.isComment()) {
            assertThat(entityManager.find(Comment.class, target.id()).getStatus())
                    .isEqualTo(blinded ? CommentStatus.BLINDED : CommentStatus.PUBLIC);
        } else {
            assertThat(entityManager.find(Post.class, target.id()).getStatus())
                    .isEqualTo(blinded ? PostStatus.BLINDED : PostStatus.PUBLIC);
        }
    }

    private static Stream<Arguments> invalidReasons() {
        return Stream.of("posts", "comments").flatMap(type -> Stream.of(
                "{}", "{\"reason\":null}", "{\"reason\":\"\"}", "{\"reason\":\"   \"}", "{\"reason\":\"UNKNOWN\"}"
        ).map(body -> Arguments.of(type, body)));
    }

    private record ReportTarget(String type, Long id, Long ownerId, Long reporterId) {

        boolean isComment() {
            return type.equals("comments");
        }

        String path() {
            return "/api/" + type + "/" + id + "/reports";
        }
    }
}
