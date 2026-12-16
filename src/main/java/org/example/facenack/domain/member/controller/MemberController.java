package org.example.facenack.domain.member.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.member.dto.MemberLoginIdCheckRequest;
import org.example.facenack.domain.member.dto.MemberLoginIdCheckResponse;
import org.example.facenack.domain.member.dto.MemberSignupRequest;
import org.example.facenack.domain.member.dto.MemberSignupResponse;
import org.example.facenack.domain.member.service.MemberService;
import org.example.facenack.global.code.SuccessCode;
import org.example.facenack.global.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<MemberSignupResponse>> signup(@Valid @RequestBody MemberSignupRequest request) {
        return ApiResponse.success(SuccessCode.CREATED, memberService.signup(request));
    }

    @GetMapping("/check-login-id")
    public ResponseEntity<ApiResponse<MemberLoginIdCheckResponse>> checkLoginId(
            @Valid @ModelAttribute MemberLoginIdCheckRequest request) {
        return ApiResponse.success(SuccessCode.OK,
                new MemberLoginIdCheckResponse(memberService.isLoginIdAvailable(request.loginId())));
    }
}
