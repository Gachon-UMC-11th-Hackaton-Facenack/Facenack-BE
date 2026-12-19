package org.example.facenack.domain.like.controller;

import org.example.facenack.domain.like.controller.docs.PostLikeControllerDocs;
import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.like.dto.PostLikeResponse;
import org.example.facenack.domain.like.service.PostLikeService;
import org.example.facenack.global.code.SuccessCode;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 게시물 좋아요 (명세 6-1, 6-2).
 *
 * <p>등록도 201 이 아니라 200 이다. 명세가 바뀐 좋아요 수를 함께 내려주는 형태라, 생성된 리소스의
 * 위치를 알려주는 201 보다 200 이 맞는다.
 */
@RestController
@RequestMapping("/api/posts/{postId}/likes")
@RequiredArgsConstructor
public class PostLikeController implements PostLikeControllerDocs {

    private final PostLikeService postLikeService;

    @PostMapping
    @Override
    public ResponseEntity<ApiResponse<PostLikeResponse>> like(
            @PathVariable("postId") Long postId,
            @AuthenticationPrincipal AuthenticatedMember member) {
        return ApiResponse.success(SuccessCode.OK, postLikeService.like(postId, member.memberId()));
    }

    @DeleteMapping
    @Override
    public ResponseEntity<ApiResponse<PostLikeResponse>> unlike(
            @PathVariable("postId") Long postId,
            @AuthenticationPrincipal AuthenticatedMember member) {
        return ApiResponse.success(SuccessCode.OK, postLikeService.unlike(postId, member.memberId()));
    }
}
