package org.example.facenack.domain.member.controller;

import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.auth.service.AuthService;
import org.example.facenack.domain.member.dto.MemberMeResponse;
import org.example.facenack.global.code.SuccessCode;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberMeController {

    private final AuthService authService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<MemberMeResponse>> getMe(
            @AuthenticationPrincipal AuthenticatedMember member) {
        return ApiResponse.success(SuccessCode.OK, authService.getMe(member.memberId()));
    }
}
