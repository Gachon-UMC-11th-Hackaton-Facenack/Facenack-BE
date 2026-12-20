package org.example.facenack.domain.post.controller;

import org.example.facenack.domain.post.controller.docs.PostControllerDocs;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.post.dto.PostCreateRequest;
import org.example.facenack.domain.post.dto.PostCreateResponse;
import org.example.facenack.domain.post.dto.PostDetailResponse;
import org.example.facenack.domain.post.dto.PostListRequest;
import org.example.facenack.domain.post.dto.PostListResponse;
import org.example.facenack.domain.post.service.PostCreateService;
import org.example.facenack.domain.post.service.PostService;
import org.example.facenack.global.code.SuccessCode;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 커뮤니티 게시물 작성·조회·삭제 (명세 4-1, 4-2, 4-3, 4-5).
 *
 * <p>목록과 상세는 로그인하지 않아도 볼 수 있다. 그때 {@code member} 가 null 로 들어오므로
 * {@link #viewerId(AuthenticatedMember)} 로 감싸서 넘긴다. 바로 {@code member.memberId()} 를
 * 부르면 비로그인 요청에서 NPE 가 난다.
 */
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController implements PostControllerDocs {

    private final PostService postService;
    private final PostCreateService postCreateService;

    /** 게시글 작성. 본문과 이미지는 받지 않고 generationId 로 생성 결과에서 가져온다. */
    @PostMapping
    @Override
    public ResponseEntity<ApiResponse<PostCreateResponse>> createPost(
            @Valid @RequestBody PostCreateRequest request,
            @AuthenticationPrincipal AuthenticatedMember member) {
        return ApiResponse.success(SuccessCode.CREATED,
                postCreateService.create(request.generationId(), member.memberId()));
    }

    /** 커뮤니티 목록. 쿼리 파라미터는 {@code @ModelAttribute} 로 묶어 받는다. */
    @GetMapping
    @Override
    public ResponseEntity<ApiResponse<PostListResponse>> getPosts(
            @Valid @ModelAttribute PostListRequest request,
            @AuthenticationPrincipal AuthenticatedMember member) {
        return ApiResponse.success(SuccessCode.OK, postService.getPosts(request, viewerId(member)));
    }

    @GetMapping("/{postId}")
    @Override
    public ResponseEntity<ApiResponse<PostDetailResponse>> getPost(
            @PathVariable("postId") Long postId,
            @AuthenticationPrincipal AuthenticatedMember member) {
        return ApiResponse.success(SuccessCode.OK, postService.getPost(postId, viewerId(member)));
    }

    /** 게시물 삭제. 작성자만 가능하며 응답 본문은 비어 있다. */
    @DeleteMapping("/{postId}")
    @Override
    public ResponseEntity<ApiResponse<Void>> deletePost(
            @PathVariable("postId") Long postId,
            @AuthenticationPrincipal AuthenticatedMember member) {
        postService.deletePost(postId, member.memberId());
        return ApiResponse.success(SuccessCode.OK);
    }

    /** 로그인하지 않았으면 null. 서비스는 이 값으로 {@code liked} 를 채울지 결정한다. */
    private Long viewerId(AuthenticatedMember member) {
        return member == null ? null : member.memberId();
    }
}
