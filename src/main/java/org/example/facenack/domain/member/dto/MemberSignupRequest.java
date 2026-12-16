package org.example.facenack.domain.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.example.facenack.domain.member.validation.BcryptPasswordLength;

public record MemberSignupRequest(
        @NotBlank(message = "아이디는 필수입니다.")
        @Size(min = 4, max = 12, message = "아이디는 4자 이상 12자 이하여야 합니다.")
        @Pattern(regexp = "[A-Za-z0-9]+", message = "아이디는 영문 대소문자와 숫자만 사용할 수 있습니다.")
        String loginId,

        @NotBlank(message = "비밀번호는 필수입니다.")
        @Size(min = 8, message = "비밀번호는 8자 이상이어야 합니다.")
        @BcryptPasswordLength
        String password,

        @NotBlank(message = "닉네임은 필수입니다.")
        @Size(min = 2, max = 10, message = "닉네임은 2자 이상 10자 이하여야 합니다.")
        String nickname
) {

    @Override
    public String toString() {
        return "MemberSignupRequest[loginId=%s, password=[REDACTED], nickname=%s]".formatted(loginId, nickname);
    }
}
