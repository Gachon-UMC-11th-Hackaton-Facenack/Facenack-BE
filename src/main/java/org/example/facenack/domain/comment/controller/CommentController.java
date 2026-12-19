package org.example.facenack.domain.comment.controller;

import org.example.facenack.domain.comment.controller.docs.CommentControllerDocs;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.comment.dto.CommentCreateRequest;
import org.example.facenack.domain.comment.dto.CommentCreateResponse;
import org.example.facenack.domain.comment.dto.CommentListResponse;
import org.example.facenack.domain.comment.service.CommentService;
import org.example.facenack.global.code.SuccessCode;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 게시물 댓글 (명세 5-1, 5-2, 5-4).
 *
 * <p>목록만 비로그인으로 볼 수 있다. 그때 {@code isMine} 은 전부 false 다.
 *
 * <p>삭제는 게시물이 아니라 댓글 식별자로 지우므로 경로가 {@code /api/comments/{commentId}} 다.
 * 그래서 클래스에 공통 경로를 두지 않고 메서드마다 전체 경로를 적었다.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CommentController implements CommentControllerDocs {

    private final CommentService commentService;

    @GetMapping("/posts/{postId}/comments")
    @Override
    public ResponseEntity<ApiResponse<CommentListResponse>> getComments(
            @PathVariable("postId") Long postId,
            @AuthenticationPrincipal AuthenticatedMember member) {
        Long viewerId = member == null ? null : member.memberId();
        return ApiResponse.success(SuccessCode.OK, commentService.getComments(postId, viewerId));
    }

    /** 댓글 작성. 커뮤니티에서 유일하게 201 을 쓰는 곳이다. */
    @PostMapping("/posts/{postId}/comments")
    @Override
    public ResponseEntity<ApiResponse<CommentCreateResponse>> createComment(
            @PathVariable("postId") Long postId,
            @AuthenticationPrincipal AuthenticatedMember member,
            @Valid @RequestBody CommentCreateRequest request) {
        return ApiResponse.success(SuccessCode.CREATED,
                commentService.createComment(postId, member.memberId(), request));
    }

    @DeleteMapping("/comments/{commentId}")
    @Override
    public ResponseEntity<ApiResponse<Void>> deleteComment(
            @PathVariable("commentId") Long commentId,
            @AuthenticationPrincipal AuthenticatedMember member) {
        commentService.deleteComment(commentId, member.memberId());
        return ApiResponse.success(SuccessCode.OK);
    }
}
