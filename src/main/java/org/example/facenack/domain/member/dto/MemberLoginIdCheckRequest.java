package org.example.facenack.domain.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MemberLoginIdCheckRequest(
        @NotBlank(message = "아이디는 필수입니다.")
        @Size(min = 4, max = 12, message = "아이디는 4자 이상 12자 이하여야 합니다.")
        @Pattern(regexp = "[A-Za-z0-9]+", message = "아이디는 영문 대소문자와 숫자만 사용할 수 있습니다.")
        String loginId
) {
}
