package org.example.facenack.domain.auth.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.facenack.domain.auth.dto.MemberLoginRequest;
import org.example.facenack.domain.auth.dto.MemberLoginResponse;
import org.example.facenack.global.common.ApiResponse;
import org.springframework.http.ResponseEntity;

/** {@link org.example.facenack.domain.auth.controller.AuthController} 의 Swagger 명세. */
@Tag(name = "1. 인증", description = "로그인, 로그아웃")
public interface AuthControllerDocs {

    @Operation(summary = "로그인",
            description = "아이디와 비밀번호로 로그인하고 accessToken 을 받아요. "
                    + "이후 요청은 Authorization: Bearer {accessToken} 헤더를 붙여요. 토큰 없이 호출할 수 있어요.")
    @SecurityRequirements
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "로그인 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "COMMON400_1 입력값 오류"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "MEMBER401 아이디 또는 비밀번호 불일치")
    })
    ResponseEntity<ApiResponse<MemberLoginResponse>> login(MemberLoginRequest request);

    @Operation(summary = "로그아웃",
            description = "서버는 토큰을 저장하지 않아서 아무 일도 하지 않고 200 을 돌려줘요. 프론트에서 토큰을 지우면 돼요.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "로그아웃 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "COMMON401 토큰 없음")
    })
    ResponseEntity<ApiResponse<Void>> logout();
}
