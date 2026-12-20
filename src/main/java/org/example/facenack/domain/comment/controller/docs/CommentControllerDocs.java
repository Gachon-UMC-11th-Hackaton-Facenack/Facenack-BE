package org.example.facenack.domain.comment.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.facenack.domain.comment.dto.CommentCreateRequest;
import org.example.facenack.domain.comment.dto.CommentCreateResponse;
import org.example.facenack.domain.comment.dto.CommentListResponse;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;

/** {@link org.example.facenack.domain.comment.controller.CommentController} 의 Swagger 명세. */
@Tag(name = "6. 댓글", description = "게시물 댓글 목록, 작성, 삭제")
public interface CommentControllerDocs {

    @Operation(summary = "댓글 목록", description = "토큰 없이 볼 수 있어요. 토큰이 없으면 isMine 은 모두 false 예요.")
    @SecurityRequirements
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공")
    })
    ResponseEntity<ApiResponse<CommentListResponse>> getComments(
            @Parameter(description = "게시물 ID", example = "1") Long postId,
            @Parameter(hidden = true) AuthenticatedMember member);

    @Operation(summary = "댓글 작성")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "작성 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "COMMON400_1 내용 오류"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "COMMON401 토큰 없음")
    })
    ResponseEntity<ApiResponse<CommentCreateResponse>> createComment(
            @Parameter(description = "게시물 ID", example = "1") Long postId,
            @Parameter(hidden = true) AuthenticatedMember member,
            CommentCreateRequest request);

    @Operation(summary = "댓글 삭제", description = "작성자만 지울 수 있어요. 응답 data 는 null 이에요.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "삭제 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "COMMON401 토큰 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "COMMENT403 작성자가 아님"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "COMMENT404 댓글 없음")
    })
    ResponseEntity<ApiResponse<Void>> deleteComment(
            @Parameter(description = "댓글 ID", example = "1") Long commentId,
            @Parameter(hidden = true) AuthenticatedMember member);
}
