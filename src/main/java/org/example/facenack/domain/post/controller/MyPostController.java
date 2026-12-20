package org.example.facenack.domain.post.controller;

import org.example.facenack.domain.post.controller.docs.MyPostControllerDocs;
import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.post.dto.MyPostsResponse;
import org.example.facenack.domain.post.service.MyPostService;
import org.example.facenack.global.code.SuccessCode;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MyPostController implements MyPostControllerDocs {

    private final MyPostService myPostService;

    @GetMapping("/posts")
    @Override
    public ResponseEntity<ApiResponse<MyPostsResponse>> getMyPosts(
            @AuthenticationPrincipal AuthenticatedMember member) {
        return ApiResponse.success(SuccessCode.OK, myPostService.getMyPosts(member.memberId()));
    }
}
