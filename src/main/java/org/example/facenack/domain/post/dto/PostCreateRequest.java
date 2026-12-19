package org.example.facenack.domain.post.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/**
 * 게시글 작성 요청 (명세 4-1, 와이어프레임 07).
 *
 * <p>이미지·과자·본문은 모두 generation 에서 가져오므로 프런트는 generationId 만 보낸다.
 *
 * <p>{@code postingAgreed} 는 07 게시 동의 모달의 동의 여부다. 저장할 컬럼이 없어 값은 남기지
 * 않고, 동의 없이 들어온 요청만 막는다. 회원가입의 동의 항목과 같은 방식이다.
 */
public record PostCreateRequest(

        @NotNull(message = "생성 결과 ID는 필수입니다.")
        Long generationId,

        @NotNull(message = "게시 동의는 필수입니다.")
        @AssertTrue(message = "게시에 동의해야 합니다.")
        Boolean postingAgreed
) {
}
