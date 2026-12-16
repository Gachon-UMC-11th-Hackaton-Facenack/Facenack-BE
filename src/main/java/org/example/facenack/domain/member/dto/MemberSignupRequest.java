package org.example.facenack.domain.member.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.example.facenack.domain.member.validation.BcryptPasswordLength;
import org.example.facenack.domain.member.validation.PasswordMatches;

@PasswordMatches
public record MemberSignupRequest(
        @NotBlank(message = "아이디는 필수입니다.")
        @Size(min = 4, max = 12, message = "아이디는 4자 이상 12자 이하여야 합니다.")
        @Pattern(regexp = "[A-Za-z0-9]+", message = "아이디는 영문 대소문자와 숫자만 사용할 수 있습니다.")
        String loginId,

        @NotBlank(message = "비밀번호는 필수입니다.")
        @Size(min = 8, message = "비밀번호는 8자 이상이어야 합니다.")
        @BcryptPasswordLength
        String password,

        @NotBlank(message = "비밀번호 확인은 필수입니다.")
        String passwordConfirm,

        @NotBlank(message = "닉네임은 필수입니다.")
        @Size(min = 2, max = 10, message = "닉네임은 2자 이상 10자 이하여야 합니다.")
        String nickname,

        @NotNull(message = "만 14세 이상 확인은 필수입니다.")
        @AssertTrue(message = "만 14세 이상이어야 합니다.")
        Boolean ageOver14,

        @NotNull(message = "서비스 이용약관 동의는 필수입니다.")
        @AssertTrue(message = "서비스 이용약관에 동의해야 합니다.")
        Boolean termsAgreed,

        @NotNull(message = "개인정보 처리방침 동의는 필수입니다.")
        @AssertTrue(message = "개인정보 처리방침에 동의해야 합니다.")
        Boolean privacyAgreed,

        @NotNull(message = "얼굴 사진 촬영 및 이용 동의는 필수입니다.")
        @AssertTrue(message = "얼굴 사진 촬영 및 이용에 동의해야 합니다.")
        Boolean facePhotoAgreed
) {

    @Override
    public String toString() {
        return "MemberSignupRequest[loginId=%s, password=[REDACTED], passwordConfirm=[REDACTED], nickname=%s]"
                .formatted(loginId, nickname);
    }
}
