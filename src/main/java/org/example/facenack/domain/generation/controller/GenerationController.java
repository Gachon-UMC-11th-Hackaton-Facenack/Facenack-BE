package org.example.facenack.domain.generation.controller;

import org.example.facenack.domain.generation.controller.docs.GenerationControllerDocs;
import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.generation.dto.GenerationCreateResponse;
import org.example.facenack.domain.generation.service.GenerationService;
import org.example.facenack.global.code.SuccessCode;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** 얼굴 분석 + 이미지 생성 (API 명세 3-1). 로그인한 사용자만 쓸 수 있다 (토큰 없으면 401 COMMON401). */
@RestController
@RequestMapping("/api/generations")
@RequiredArgsConstructor
public class GenerationController implements GenerationControllerDocs {

    private final GenerationService generationService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Override
    public ResponseEntity<ApiResponse<GenerationCreateResponse>> create(
            @AuthenticationPrincipal AuthenticatedMember member,
            @RequestParam("image") MultipartFile image) throws IOException {
        Long memberId = member == null ? null : member.memberId(); // 비로그인이면 서비스가 COMMON401
        return ApiResponse.success(SuccessCode.CREATED, generationService.create(memberId, image.getBytes()));
    }
}
