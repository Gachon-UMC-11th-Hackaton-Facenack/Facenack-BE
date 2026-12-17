package org.example.facenack.domain.member.controller;

import org.example.facenack.domain.member.dto.MemberSignupRequest;
import org.example.facenack.domain.member.dto.MemberSignupResponse;
import org.example.facenack.domain.member.service.MemberService;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.example.facenack.global.security.JwtConfig;
import org.example.facenack.global.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MemberController.class)
@Import({SecurityConfig.class, JwtConfig.class})
@ActiveProfiles("test")
class MemberControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MemberService memberService;

    @Test
    void signupReturnsCreatedWithMemberId() throws Exception {
        when(memberService.signup(any(MemberSignupRequest.class))).thenReturn(new MemberSignupResponse(1L));

        mockMvc.perform(post("/api/members/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody("facenack01", "password123!", "에코")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isSuccess").value(true))
                .andExpect(jsonPath("$.code").value("COMMON201"))
                .andExpect(jsonPath("$.data.memberId").value(1))
                .andExpect(jsonPath("$.data.password").doesNotExist());
    }

    @Test
    void signupReturnsConflictForDuplicateLoginId() throws Exception {
        when(memberService.signup(any(MemberSignupRequest.class)))
                .thenThrow(new CustomException(ErrorCode.DUPLICATE_LOGIN_ID));

        mockMvc.perform(post("/api/members/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody("facenack01", "password123!", "에코")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.isSuccess").value(false))
                .andExpect(jsonPath("$.code").value("MEMBER409"));
    }

    @Test
    void signupReturnsConflictForDuplicateNickname() throws Exception {
        when(memberService.signup(any(MemberSignupRequest.class)))
                .thenThrow(new CustomException(ErrorCode.DUPLICATE_NICKNAME));

        mockMvc.perform(post("/api/members/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody("facenack01", "password123!", "에코")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.isSuccess").value(false))
                .andExpect(jsonPath("$.code").value("MEMBER409_2"))
                .andExpect(jsonPath("$.message").value("이미 사용 중인 닉네임입니다."));
    }

    @ParameterizedTest
    @MethodSource("invalidSignupRequests")
    void signupRejectsInvalidInput(String body, String field) throws Exception {
        mockMvc.perform(post("/api/members/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.isSuccess").value(false))
                .andExpect(jsonPath("$.code").value("COMMON400_1"))
                .andExpect(jsonPath("$.data." + field).isString());

        verifyNoInteractions(memberService);
    }

    @ParameterizedTest
    @MethodSource("validBoundaryRequests")
    void signupAcceptsLengthBoundaries(String body) throws Exception {
        when(memberService.signup(any(MemberSignupRequest.class))).thenReturn(new MemberSignupResponse(1L));

        mockMvc.perform(post("/api/members/signup").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("COMMON201"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void checkLoginIdReturnsAvailabilityWithOk(boolean available) throws Exception {
        when(memberService.isLoginIdAvailable("facenack01")).thenReturn(available);

        mockMvc.perform(get("/api/members/check-login-id").param("loginId", "facenack01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isSuccess").value(true))
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data.available").value(available));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ab12", "A1b2C3d4E5f6", "1234", "abcd"})
    void checkLoginIdAcceptsLengthBoundariesAndAlphanumericIds(String loginId) throws Exception {
        when(memberService.isLoginIdAvailable(loginId)).thenReturn(true);

        mockMvc.perform(get("/api/members/check-login-id").param("loginId", loginId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data.available").value(true));
    }

    @ParameterizedTest
    @MethodSource("invalidLoginIds")
    void checkLoginIdRejectsInvalidInput(String loginId) throws Exception {
        mockMvc.perform(get("/api/members/check-login-id").param("loginId", loginId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_1"))
                .andExpect(jsonPath("$.data.loginId").isString());

        verifyNoInteractions(memberService);
    }

    @Test
    void checkLoginIdRejectsMissingParameter() throws Exception {
        mockMvc.perform(get("/api/members/check-login-id"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_1"))
                .andExpect(jsonPath("$.data.loginId").isString());

        verifyNoInteractions(memberService);
    }

    private static Stream<Arguments> invalidSignupRequests() {
        return Stream.of(
                Arguments.of("{}", "loginId"),
                Arguments.of("{\"password\":\"password123!\",\"nickname\":\"에코\"}", "loginId"),
                Arguments.of("{\"loginId\":\"facenack01\",\"nickname\":\"에코\"}", "password"),
                Arguments.of("{\"loginId\":\"facenack01\",\"password\":\"password123!\"}", "nickname"),
                Arguments.of("{\"loginId\":\"facenack01\",\"password\":null,\"nickname\":\"에코\"}", "password"),
                Arguments.of(signupBody("", "password123!", "에코"), "loginId"),
                Arguments.of(signupBody("   ", "password123!", "에코"), "loginId"),
                Arguments.of(signupBody("facenack01", "", "에코"), "password"),
                Arguments.of(signupBody("facenack01", "        ", "에코"), "password"),
                Arguments.of(signupBody("facenack01", "password123!", ""), "nickname"),
                Arguments.of(signupBody("facenack01", "password123!", "   "), "nickname"),
                Arguments.of(signupBody("a".repeat(51), "password123!", "에코"), "loginId"),
                Arguments.of(signupBody("abc", "password123!", "에코"), "loginId"),
                Arguments.of(signupBody("a".repeat(13), "password123!", "에코"), "loginId"),
                Arguments.of(signupBody("facenack_01", "password123!", "에코"), "loginId"),
                Arguments.of(signupBody("facenack!", "password123!", "에코"), "loginId"),
                Arguments.of(signupBody("회원아이디", "password123!", "에코"), "loginId"),
                Arguments.of(signupBody("ab cd", "password123!", "에코"), "loginId"),
                Arguments.of(signupBody(" abcd", "password123!", "에코"), "loginId"),
                Arguments.of(signupBody("abcd ", "password123!", "에코"), "loginId"),
                Arguments.of(signupBody("facenack01", "1234567", "에코"), "password"),
                Arguments.of(signupBody("facenack01", "a".repeat(73), "에코"), "password"),
                Arguments.of(signupBody("facenack01", "가".repeat(25), "에코"), "password"),
                Arguments.of(signupBody("facenack01", "😀".repeat(19), "에코"), "password"),
                Arguments.of(signupBody("facenack01", "a".repeat(69) + "😀", "에코"), "password"),
                Arguments.of(signupBody("facenack01", "password123!", "가".repeat(31)), "nickname"),
                Arguments.of(signupBody("facenack01", "password123!", "가"), "nickname"),
                Arguments.of(signupBody("facenack01", "password123!", "가".repeat(11)), "nickname")
        );
    }

    private static Stream<String> validBoundaryRequests() {
        return Stream.of(
                signupBody("Ab12", "12345678", "한글"),
                signupBody("A1b2C3d4E5f6", "12345678", "가".repeat(10)),
                signupBody("1234", "password123!", "에코"),
                signupBody("abcd", "password123!", "에코"),
                signupBody("facenack01", "a".repeat(72), "에코"),
                signupBody("facenack01", "가".repeat(24), "에코"),
                signupBody("facenack01", "😀".repeat(18), "에코"),
                signupBody("facenack01", "a".repeat(68) + "😀", "에코")
        );
    }

    private static Stream<String> invalidLoginIds() {
        return Stream.of("", "   ", "a".repeat(51), "abc", "a".repeat(13),
                "facenack_01", "facenack!", "회원아이디", "ab cd", " abcd", "abcd ");
    }

    private static String signupBody(String loginId, String password, String nickname) {
        return """
                {"loginId":"%s","password":"%s","passwordConfirm":"%s","nickname":"%s","ageOver14":true,"termsAgreed":true,"privacyAgreed":true,"facePhotoAgreed":true}
                """.formatted(loginId, password, password, nickname);
    }

    @ParameterizedTest
    @MethodSource("invalidConfirmationAndAgreements")
    void signupRejectsInvalidConfirmationAndAgreements(String body, String field) throws Exception {
        mockMvc.perform(post("/api/members/signup").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_1"))
                .andExpect(jsonPath("$.data." + field).isString());

        verifyNoInteractions(memberService);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void checkNicknameReturnsAvailabilityWithOk(boolean available) throws Exception {
        when(memberService.isNicknameAvailable("과자왕")).thenReturn(available);

        mockMvc.perform(get("/api/members/check-nickname").param("nickname", "과자왕"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isSuccess").value(true))
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data.available").value(available));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "가", "가나다라마바사아자차카"})
    void checkNicknameRejectsInvalidInput(String nickname) throws Exception {
        mockMvc.perform(get("/api/members/check-nickname").param("nickname", nickname))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_1"))
                .andExpect(jsonPath("$.data.nickname").isString());

        verifyNoInteractions(memberService);
    }

    @Test
    void checkNicknameRejectsMissingParameter() throws Exception {
        mockMvc.perform(get("/api/members/check-nickname"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_3"));

        verifyNoInteractions(memberService);
    }

    private static Stream<Arguments> invalidConfirmationAndAgreements() {
        String body = signupBody("facenack01", "password123!", "과자왕");
        Stream<Arguments> confirmations = Stream.of(
                Arguments.of(body.replace(",\"passwordConfirm\":\"password123!\"", ""), "passwordConfirm"),
                Arguments.of(body.replace("\"passwordConfirm\":\"password123!\"", "\"passwordConfirm\":null"), "passwordConfirm"),
                Arguments.of(body.replace("\"passwordConfirm\":\"password123!\"", "\"passwordConfirm\":\"   \""), "passwordConfirm"),
                Arguments.of(body.replace("\"passwordConfirm\":\"password123!\"", "\"passwordConfirm\":\"different123!\""), "passwordConfirm")
        );
        Stream<Arguments> agreements = Stream.of("ageOver14", "termsAgreed", "privacyAgreed", "facePhotoAgreed")
                .flatMap(field -> Stream.of(
                        Arguments.of(body.replace(",\"" + field + "\":true", ""), field),
                        Arguments.of(body.replace("\"" + field + "\":true", "\"" + field + "\":null"), field),
                        Arguments.of(body.replace("\"" + field + "\":true", "\"" + field + "\":false"), field)
                ));
        return Stream.concat(confirmations, agreements);
    }
}
