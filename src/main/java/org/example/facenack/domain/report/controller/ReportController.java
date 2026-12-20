package org.example.facenack.domain.report.controller;

import org.example.facenack.domain.report.controller.docs.ReportControllerDocs;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.report.dto.ReportRequest;
import org.example.facenack.domain.report.dto.ReportResponse;
import org.example.facenack.domain.report.service.ReportService;
import org.example.facenack.global.code.SuccessCode;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReportController implements ReportControllerDocs {

    private final ReportService reportService;

    @PostMapping("/posts/{postId}/reports")
    @Override
    public ResponseEntity<ApiResponse<ReportResponse>> reportPost(
            @PathVariable("postId") Long postId,
            @AuthenticationPrincipal AuthenticatedMember member,
            @Valid @RequestBody ReportRequest request) {
        return ApiResponse.success(SuccessCode.CREATED,
                reportService.reportPost(postId, member.memberId(), request.toReportReason()));
    }

    @PostMapping("/comments/{commentId}/reports")
    @Override
    public ResponseEntity<ApiResponse<ReportResponse>> reportComment(
            @PathVariable("commentId") Long commentId,
            @AuthenticationPrincipal AuthenticatedMember member,
            @Valid @RequestBody ReportRequest request) {
        return ApiResponse.success(SuccessCode.CREATED,
                reportService.reportComment(commentId, member.memberId(), request.toReportReason()));
    }
}
