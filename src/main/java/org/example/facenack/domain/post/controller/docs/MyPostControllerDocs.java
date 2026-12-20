package org.example.facenack.domain.post.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.facenack.domain.post.dto.MyPostsResponse;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;

/** {@link org.example.facenack.domain.post.controller.MyPostController} 의 Swagger 명세. */
@Tag(name = "5. 게시물")
public interface MyPostControllerDocs {

    @Operation(summary = "내 게시물 목록", description = "내가 올린 게시물을 돌려줘요.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "COMMON401 토큰 없음")
    })
    ResponseEntity<ApiResponse<MyPostsResponse>> getMyPosts(@Parameter(hidden = true) AuthenticatedMember member);
}
