package org.example.facenack.domain.report.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.facenack.domain.report.dto.ReportRequest;
import org.example.facenack.domain.report.dto.ReportResponse;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;

/** {@link org.example.facenack.domain.report.controller.ReportController} 의 Swagger 명세. */
@Tag(name = "8. 신고", description = "게시물, 댓글 신고")
public interface ReportControllerDocs {

    @Operation(summary = "게시물 신고",
            description = """
                    reason 은 UNAUTHORIZED_FACE, HARASSMENT, INAPPROPRIATE_IMAGE 중 하나예요.
                    신고가 10건 쌓이면 게시물이 숨겨져요. 내 게시물은 신고할 수 없어요.
                    """)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "신고 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "COMMON400_1 사유 오류"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "COMMON401 토큰 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "POST403 내 게시물"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "POST404 게시물 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "REPORT409 이미 신고함")
    })
    ResponseEntity<ApiResponse<ReportResponse>> reportPost(
            @Parameter(description = "게시물 ID", example = "1") Long postId,
            @Parameter(hidden = true) AuthenticatedMember member,
            ReportRequest request);

    @Operation(summary = "댓글 신고",
            description = """
                    reason 은 UNAUTHORIZED_FACE, HARASSMENT, INAPPROPRIATE_IMAGE 중 하나예요.
                    신고가 10건 쌓이면 댓글이 숨겨져요. 내 댓글은 신고할 수 없어요.
                    """)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "신고 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "COMMON400_1 사유 오류"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "COMMON401 토큰 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "COMMENT403 내 댓글"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "COMMENT404 댓글 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "REPORT409 이미 신고함")
    })
    ResponseEntity<ApiResponse<ReportResponse>> reportComment(
            @Parameter(description = "댓글 ID", example = "1") Long commentId,
            @Parameter(hidden = true) AuthenticatedMember member,
            ReportRequest request);
}
