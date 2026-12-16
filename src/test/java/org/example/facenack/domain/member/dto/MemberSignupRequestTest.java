package org.example.facenack.domain.member.dto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class MemberSignupRequestTest {

    @ParameterizedTest
    @ValueSource(strings = {"password123!", "한글비밀번호123!"})
    void toStringRedactsPasswordWithoutChangingRequestValues(String password) {
        MemberSignupRequest request = new MemberSignupRequest("facenack01", password, "differentConfirm123!", "에코", true, true, true, true);

        assertThat(request.toString())
                .contains("loginId=facenack01", "password=[REDACTED]", "nickname=에코")
                .doesNotContain(password, "differentConfirm123!");
        assertThat(request.loginId()).isEqualTo("facenack01");
        assertThat(request.password()).isEqualTo(password);
        assertThat(request.passwordConfirm()).isEqualTo("differentConfirm123!");
        assertThat(request.toString()).contains("passwordConfirm=[REDACTED]");
        assertThat(request.nickname()).isEqualTo("에코");
    }

    @Test
    void toStringRedactsNullPassword() {
        MemberSignupRequest request = new MemberSignupRequest(null, null, null, null, null, null, null, null);

        assertThat(request.toString()).contains("password=[REDACTED]").contains("passwordConfirm=[REDACTED]").doesNotContain("password=null", "passwordConfirm=null");
    }
}
