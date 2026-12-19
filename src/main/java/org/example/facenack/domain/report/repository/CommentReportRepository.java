package org.example.facenack.domain.report.repository;

import org.example.facenack.domain.report.entity.CommentReport;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentReportRepository extends JpaRepository<CommentReport, Long> {

    boolean existsByCommentIdAndMemberId(Long commentId, Long memberId);

    long countByCommentId(Long commentId);
}
