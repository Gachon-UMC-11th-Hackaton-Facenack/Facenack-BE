package org.example.facenack.domain.like.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.facenack.domain.like.dto.PostLikeResponse;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;

/** {@link org.example.facenack.domain.like.controller.PostLikeController} 의 Swagger 명세. */
@Tag(name = "7. 좋아요", description = "게시물 좋아요 등록, 취소")
public interface PostLikeControllerDocs {

    @Operation(summary = "좋아요", description = "바뀐 좋아요 수를 함께 돌려줘서 201 이 아니라 200 이에요.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "좋아요 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "COMMON401 토큰 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "POST404 게시물 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "LIKE409 이미 좋아요함")
    })
    ResponseEntity<ApiResponse<PostLikeResponse>> like(
            @Parameter(description = "게시물 ID", example = "1") Long postId,
            @Parameter(hidden = true) AuthenticatedMember member);

    @Operation(summary = "좋아요 취소")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "취소 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "COMMON401 토큰 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "POST404 게시물 없음 / LIKE404 좋아요를 누르지 않음")
    })
    ResponseEntity<ApiResponse<PostLikeResponse>> unlike(
            @Parameter(description = "게시물 ID", example = "1") Long postId,
            @Parameter(hidden = true) AuthenticatedMember member);
}
