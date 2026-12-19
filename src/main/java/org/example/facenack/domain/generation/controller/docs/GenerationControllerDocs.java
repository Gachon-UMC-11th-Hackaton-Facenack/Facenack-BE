package org.example.facenack.domain.generation.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.facenack.domain.generation.dto.GenerationCreateResponse;
import org.example.facenack.global.common.ApiResponse;
import org.example.facenack.global.security.AuthenticatedMember;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** {@link org.example.facenack.domain.generation.controller.GenerationController} 의 Swagger 명세. */
@Tag(name = "3. AI 생성", description = "얼굴 사진으로 닮은 과자를 찾고 과자 캐릭터 이미지를 만들어요")
public interface GenerationControllerDocs {

    @Operation(summary = "얼굴 분석 + 과자 이미지 생성",
            description = """
                    multipart/form-data 의 image 필드로 얼굴 사진을 보내요 (최대 20MB).
                    - 얼굴을 분석해 닮은 과자 1~3위(rankings)를 고르고, 1위 과자로 캐릭터 이미지(resultImageUrl)를 만들어요.
                    - rankings 의 각 항목에는 과자 봉투 사진(packageImageUrl)이 들어 있어요.
                    - 1위 과자가 도감에 수집돼요.
                    - AI 호출 때문에 응답까지 10~25초 걸려요. 프론트 타임아웃을 넉넉히 잡아 주세요.
                    """)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "생성 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "COMMON400 이미지가 비었거나 읽을 수 없음 / GEN400 얼굴을 찾지 못함"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "COMMON401 토큰 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "MEMBER404 회원 없음 / SNACK404 과자 데이터 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500", description = "GEN500 이미지 생성 실패")
    })
    ResponseEntity<ApiResponse<GenerationCreateResponse>> create(
            @Parameter(hidden = true) AuthenticatedMember member,
            @Parameter(description = "얼굴 사진 (jpg, png 등)") MultipartFile image) throws IOException;
}
