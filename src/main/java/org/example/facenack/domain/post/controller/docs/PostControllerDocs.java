package org.example.facenack.domain.post.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.example.facenack.domain.post.dto.PostCreateRequest;
import org.example.facenack.domain.post.dto.PostCreateResponse;
import org.example.facenack.domain.post.dto.PostDetailResponse;
import org.example.facenack.domain.post.dto.PostListRequest;
import org.example.facenack.domain.post.dto.PostListResponse;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;

/** {@link org.example.facenack.domain.post.controller.PostController} 의 Swagger 명세. */
@Tag(name = "5. 게시물", description = "커뮤니티 게시물 작성, 목록, 상세, 삭제")
public interface PostControllerDocs {

    @Operation(summary = "게시물 작성",
            description = "본문과 이미지는 받지 않고, generationId 의 생성 결과로 게시물을 만들어요. 생성 결과 하나당 게시물은 하나예요.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "작성 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "COMMON400_1 generationId 누락"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "COMMON401 토큰 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "GEN403 내 생성 결과가 아님"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "GEN404 생성 결과 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "GEN409 이미 게시물로 올림")
    })
    ResponseEntity<ApiResponse<PostCreateResponse>> createPost(
            PostCreateRequest request, @Parameter(hidden = true) AuthenticatedMember member);

    @Operation(summary = "게시물 목록",
            description = """
                    토큰 없이 볼 수 있어요. 토큰이 있으면 liked 가 채워져요.
                    - sort: like(기본) 또는 latest
                    - offset: 시작 위치(기본 0), limit: 개수(기본 9, 최대 50)
                    - 첫 화면은 9개, 더 보기부터는 offset 을 이어서 12개씩 불러요.
                    """)
    @SecurityRequirements
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "COMMON400_1 정렬값·범위 오류")
    })
    ResponseEntity<ApiResponse<PostListResponse>> getPosts(
            @ParameterObject PostListRequest request,
            @Parameter(hidden = true) AuthenticatedMember member);

    @Operation(summary = "게시물 상세", description = "토큰 없이 볼 수 있어요. 토큰이 있으면 liked, isMine 이 채워져요.")
    @SecurityRequirements
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "POST404 게시물 없음 / POST404_1 신고 누적으로 숨겨진 게시물")
    })
    ResponseEntity<ApiResponse<PostDetailResponse>> getPost(
            @Parameter(description = "게시물 ID", example = "1") Long postId,
            @Parameter(hidden = true) AuthenticatedMember member);

    @Operation(summary = "게시물 삭제", description = "작성자만 지울 수 있어요. 응답 data 는 null 이에요.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "삭제 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "COMMON401 토큰 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "POST403 작성자가 아님"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "POST404 게시물 없음")
    })
    ResponseEntity<ApiResponse<Void>> deletePost(
            @Parameter(description = "게시물 ID", example = "1") Long postId,
            @Parameter(hidden = true) AuthenticatedMember member);
}
