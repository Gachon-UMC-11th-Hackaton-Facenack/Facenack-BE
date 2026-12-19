package org.example.facenack.domain.snack.controller;

import org.example.facenack.domain.snack.controller.docs.SnackCollectionControllerDocs;
import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.snack.dto.SnackCollectionResponse;
import org.example.facenack.domain.snack.service.SnackCollectionService;
import org.example.facenack.global.code.SuccessCode;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 과자 도감 조회. 로그인한 사용자만 쓸 수 있다 (토큰 없으면 401 COMMON401). */
@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
public class SnackCollectionController implements SnackCollectionControllerDocs {

    private final SnackCollectionService snackCollectionService;

    @GetMapping("/snack-collections")
    @Override
    public ResponseEntity<ApiResponse<SnackCollectionResponse>> getSnackCollections(
            @AuthenticationPrincipal AuthenticatedMember member) {
        return ApiResponse.success(SuccessCode.OK, snackCollectionService.getSnackCollection(member.memberId()));
    }
}
