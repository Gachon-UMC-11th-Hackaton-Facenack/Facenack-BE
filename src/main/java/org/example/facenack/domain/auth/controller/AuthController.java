package org.example.facenack.domain.auth.controller;

import org.example.facenack.domain.auth.controller.docs.AuthControllerDocs;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.auth.dto.MemberLoginRequest;
import org.example.facenack.domain.auth.dto.MemberLoginResponse;
import org.example.facenack.domain.auth.service.AuthService;
import org.example.facenack.global.code.SuccessCode;
import org.example.facenack.global.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class    AuthController implements AuthControllerDocs {

    private final AuthService authService;

    @PostMapping("/login")
    @Override
    public ResponseEntity<ApiResponse<MemberLoginResponse>> login(@Valid @RequestBody MemberLoginRequest request) {
        return ApiResponse.success(SuccessCode.OK, authService.login(request));
    }

    @PostMapping("/logout")
    @Override
    public ResponseEntity<ApiResponse<Void>> logout() {
        return ApiResponse.success(SuccessCode.OK);
    }
}
