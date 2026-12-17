package org.example.facenack.domain.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.example.facenack.domain.member.validation.BcryptPasswordLength;

public record MemberLoginRequest(
        @NotBlank(message = "아이디는 필수입니다.")
        @Size(max = 50, message = "아이디는 50자 이하여야 합니다.")
        String loginId,

        @NotBlank(message = "비밀번호는 필수입니다.")
        @BcryptPasswordLength
        String password
) {

    @Override
    public String toString() {
        return "MemberLoginRequest[loginId=%s, password=[REDACTED]]".formatted(loginId);
    }
}
