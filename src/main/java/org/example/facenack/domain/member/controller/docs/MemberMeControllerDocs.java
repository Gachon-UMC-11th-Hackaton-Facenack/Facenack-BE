package org.example.facenack.domain.member.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.facenack.domain.member.dto.MemberMeResponse;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;

/** {@link org.example.facenack.domain.member.controller.MemberMeController} 의 Swagger 명세. */
@Tag(name = "2. 회원")
public interface MemberMeControllerDocs {

    @Operation(summary = "내 정보 조회", description = "토큰의 회원 정보를 돌려줘요.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = "COMMON401 토큰 없음 또는 토큰의 회원이 없음")
    })
    ResponseEntity<ApiResponse<MemberMeResponse>> getMe(@Parameter(hidden = true) AuthenticatedMember member);
}
