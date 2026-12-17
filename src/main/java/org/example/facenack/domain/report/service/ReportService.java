package org.example.facenack.domain.report.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.comment.entity.Comment;
import org.example.facenack.domain.comment.entity.CommentStatus;
import org.example.facenack.domain.post.entity.Post;
import org.example.facenack.domain.post.repository.PostRepository;
import org.example.facenack.domain.report.dto.ReportResponse;
import org.example.facenack.domain.report.entity.CommentReport;
import org.example.facenack.domain.report.entity.PostReport;
import org.example.facenack.domain.report.entity.ReportReason;
import org.example.facenack.domain.report.repository.CommentReportRepository;
import org.example.facenack.domain.report.repository.PostReportRepository;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ReportService {

    private static final int BLIND_THRESHOLD = 10;

    private final EntityManager entityManager;
    private final PostReportRepository postReportRepository;
    private final CommentReportRepository commentReportRepository;
    private final PostRepository postRepository;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReportResponse reportPost(Long postId, Long memberId, ReportReason reason) {
        Post post = entityManager.find(Post.class, postId, LockModeType.PESSIMISTIC_WRITE);
        if (post == null) {
            throw new CustomException(ErrorCode.POST_NOT_FOUND);
        }
        if (post.isOwnedBy(memberId)) {
            throw new CustomException(ErrorCode.POST_FORBIDDEN);
        }
        if (postReportRepository.existsByPostIdAndMemberId(postId, memberId)) {
            throw new CustomException(ErrorCode.DUPLICATE_REPORT);
        }

        PostReport report = PostReport.builder().postId(postId).memberId(memberId).reason(reason).build();
        try {
            postReportRepository.saveAndFlush(report);
        } catch (DataIntegrityViolationException exception) {
            if (isDuplicateReport(exception, "uk_post_report_post_member")) {
                throw new CustomException(ErrorCode.DUPLICATE_REPORT);
            }
            throw exception;
        }
        if (postReportRepository.countByPostId(postId) >= BLIND_THRESHOLD) {
            post.blind();
        }
        return new ReportResponse(report.getId());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReportResponse reportComment(Long commentId, Long memberId, ReportReason reason) {
        Comment comment = entityManager.find(Comment.class, commentId, LockModeType.PESSIMISTIC_WRITE);
        if (comment == null) {
            throw new CustomException(ErrorCode.COMMENT_NOT_FOUND);
        }
        if (comment.isOwnedBy(memberId)) {
            throw new CustomException(ErrorCode.COMMENT_FORBIDDEN);
        }
        if (commentReportRepository.existsByCommentIdAndMemberId(commentId, memberId)) {
            throw new CustomException(ErrorCode.DUPLICATE_REPORT);
        }

        CommentReport report = CommentReport.builder().commentId(commentId).memberId(memberId).reason(reason).build();
        try {
            commentReportRepository.saveAndFlush(report);
        } catch (DataIntegrityViolationException exception) {
            if (isDuplicateReport(exception, "uk_comment_report_comment_member")) {
                throw new CustomException(ErrorCode.DUPLICATE_REPORT);
            }
            throw exception;
        }
        if (commentReportRepository.countByCommentId(commentId) >= BLIND_THRESHOLD
                && comment.getStatus() == CommentStatus.PUBLIC) {
            comment.blind();
            postRepository.decreaseCommentCount(comment.getPostId());
        }
        return new ReportResponse(report.getId());
    }

    private boolean isDuplicateReport(DataIntegrityViolationException exception, String expectedName) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation) {
                SQLException sqlException = violation.getSQLException();
                boolean mysqlUnique = sqlException.getErrorCode() == 1062 && "23000".equals(sqlException.getSQLState());
                boolean h2Unique = sqlException.getErrorCode() == 23505 && "23505".equals(sqlException.getSQLState());
                String constraintName = violation.getConstraintName();
                if ((mysqlUnique || h2Unique) && constraintName != null) {
                    String normalizedName = constraintName.toLowerCase(Locale.ROOT);
                    int descriptionIndex = normalizedName.indexOf(" on ");
                    if (descriptionIndex >= 0) {
                        normalizedName = normalizedName.substring(0, descriptionIndex);
                    }
                    normalizedName = normalizedName.replace("\"", "").replace("`", "").trim();
                    normalizedName = normalizedName.substring(normalizedName.lastIndexOf('.') + 1);
                    if (normalizedName.equals(expectedName)
                            || (h2Unique && normalizedName.matches(expectedName + "_index_[0-9a-f]+"))) {
                        return true;
                    }
                }
            }
            cause = cause.getCause();
        }
        return false;
    }
}
