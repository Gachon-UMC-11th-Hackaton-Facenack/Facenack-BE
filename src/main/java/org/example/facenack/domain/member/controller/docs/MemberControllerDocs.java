package org.example.facenack.domain.member.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.example.facenack.domain.member.dto.MemberLoginIdCheckRequest;
import org.example.facenack.domain.member.dto.MemberLoginIdCheckResponse;
import org.example.facenack.domain.member.dto.MemberNicknameCheckResponse;
import org.example.facenack.domain.member.dto.MemberSignupRequest;
import org.example.facenack.domain.member.dto.MemberSignupResponse;
import org.example.facenack.global.common.ApiResponse;
import org.springframework.http.ResponseEntity;

/** {@link org.example.facenack.domain.member.controller.MemberController} 의 Swagger 명세. */
@Tag(name = "2. 회원", description = "회원가입, 아이디·닉네임 중복 확인, 내 정보")
public interface MemberControllerDocs {

    @Operation(summary = "회원가입", description = "토큰 없이 호출할 수 있어요.")
    @SecurityRequirements
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "가입 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "COMMON400_1 입력값 오류"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
                    description = "MEMBER409 아이디 중복 / MEMBER409_2 닉네임 중복")
    })
    ResponseEntity<ApiResponse<MemberSignupResponse>> signup(MemberSignupRequest request);

    @Operation(summary = "아이디 중복 확인",
            description = "쓸 수 있으면 available=true 예요. 토큰 없이 호출할 수 있어요.")
    @SecurityRequirements
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "확인 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "COMMON400_1 아이디 형식 오류")
    })
    ResponseEntity<ApiResponse<MemberLoginIdCheckResponse>> checkLoginId(
            @ParameterObject MemberLoginIdCheckRequest request);

    @Operation(summary = "닉네임 중복 확인",
            description = "쓸 수 있으면 available=true 예요. 토큰 없이 호출할 수 있어요.")
    @SecurityRequirements
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "확인 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "COMMON400_1 닉네임 형식 오류")
    })
    ResponseEntity<ApiResponse<MemberNicknameCheckResponse>> checkNickname(
            @Parameter(description = "확인할 닉네임", example = "과자왕") String nickname);
}
