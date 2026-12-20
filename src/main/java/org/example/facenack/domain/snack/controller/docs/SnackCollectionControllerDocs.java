package org.example.facenack.domain.snack.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.facenack.domain.snack.dto.SnackCollectionResponse;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;

/** {@link org.example.facenack.domain.snack.controller.SnackCollectionController} 의 Swagger 명세. */
@Tag(name = "4. 과자 도감", description = "내가 모은 과자")
public interface SnackCollectionControllerDocs {

    @Operation(summary = "과자 도감 조회",
            description = """
                    과자 36개 전체를 snackId 순으로 돌려주고, 내가 모은 과자는 collected=true 예요.
                    - 생성 결과에서 1위로 나온 과자가 모은 과자예요. 게시글 작성 여부와 상관없어요.
                    - 같은 과자를 여러 번 받았으면 resultImageUrl 은 가장 최근 생성 이미지예요.
                    - 모으지 않은 과자는 resultImageUrl 이 null 이에요.
                    - normalCount 는 NORMAL 과자 수, rareCount 는 RARE + BLANK 과자 수예요.
                    """)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "COMMON401 토큰 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "MEMBER404 회원 없음")
    })
    ResponseEntity<ApiResponse<SnackCollectionResponse>> getSnackCollections(
            @Parameter(hidden = true) AuthenticatedMember member);
}
