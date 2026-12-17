package org.example.facenack.domain.report.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.example.facenack.domain.comment.entity.Comment;
import org.example.facenack.domain.post.entity.Post;
import org.example.facenack.domain.post.repository.PostRepository;
import org.example.facenack.domain.report.entity.CommentReport;
import org.example.facenack.domain.report.entity.PostReport;
import org.example.facenack.domain.report.entity.ReportReason;
import org.example.facenack.domain.report.repository.CommentReportRepository;
import org.example.facenack.domain.report.repository.PostReportRepository;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private EntityManager entityManager;

    @Mock
    private PostReportRepository postReportRepository;

    @Mock
    private CommentReportRepository commentReportRepository;

    @Mock
    private PostRepository postRepository;

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportService(entityManager, postReportRepository, commentReportRepository, postRepository);
    }

    @ParameterizedTest
    @CsvSource({
            "false,1062,23000,facenack.uk_post_report_post_member",
            "true,1062,23000,facenack.uk_comment_report_comment_member",
            "false,23505,23505,PUBLIC.UK_POST_REPORT_POST_MEMBER_INDEX_1",
            "true,23505,23505,PUBLIC.UK_COMMENT_REPORT_COMMENT_MEMBER_INDEX_1"
    })
    void translatesOnlyTargetReportUniqueConstraint(boolean comment, int errorCode, String state, String constraint) {
        DataIntegrityViolationException exception = databaseError(errorCode, state, constraint);
        if (comment) {
            when(entityManager.find(Comment.class, 1L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(mock(Comment.class));
            when(commentReportRepository.saveAndFlush(any(CommentReport.class))).thenThrow(exception);
        } else {
            when(entityManager.find(Post.class, 1L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(mock(Post.class));
            when(postReportRepository.saveAndFlush(any(PostReport.class))).thenThrow(exception);
        }

        assertThatThrownBy(() -> {
            if (comment) {
                reportService.reportComment(1L, 2L, ReportReason.SPAM);
            } else {
                reportService.reportPost(1L, 2L, ReportReason.SPAM);
            }
        }).isInstanceOfSatisfying(CustomException.class,
                failure -> assertThat(failure.getBaseCode()).isEqualTo(ErrorCode.DUPLICATE_REPORT));
    }

    @ParameterizedTest
    @MethodSource("unrelatedDatabaseErrors")
    void doesNotTranslateUnrelatedDatabaseErrors(int errorCode, String state, String constraint) {
        DataIntegrityViolationException exception = databaseError(errorCode, state, constraint);
        when(entityManager.find(Post.class, 1L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(mock(Post.class));
        when(postReportRepository.saveAndFlush(any(PostReport.class))).thenThrow(exception);

        assertThatThrownBy(() -> reportService.reportPost(1L, 2L, ReportReason.SPAM)).isSameAs(exception);
    }

    private static DataIntegrityViolationException databaseError(int errorCode, String state, String constraint) {
        return new DataIntegrityViolationException("Insert failed", new ConstraintViolationException(
                "Constraint violation", new SQLException("Database error", state, errorCode), constraint));
    }

    private static Stream<Arguments> unrelatedDatabaseErrors() {
        return Stream.of(
                Arguments.of(1452, "23000", "uk_post_report_post_member"),
                Arguments.of(1062, "23000", "uk_other_constraint"),
                Arguments.of(23505, "23505", null)
        );
    }
}
