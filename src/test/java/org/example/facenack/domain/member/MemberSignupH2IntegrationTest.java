package org.example.facenack.domain.member;

import com.jayway.jsonpath.JsonPath;
import org.example.facenack.domain.member.entity.Member;
import org.example.facenack.domain.member.repository.MemberRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MemberSignupH2IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoSpyBean
    private MemberRepository memberRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void signupPersistsMemberWithBcryptPasswordAndKoreanNickname() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/members/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody("member01", "한글닉네임")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("COMMON201"))
                .andExpect(jsonPath("$.data.memberId").isNumber())
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andReturn();

        Number memberId = JsonPath.read(result.getResponse().getContentAsString(), "$.data.memberId");
        Member member = memberRepository.findById(memberId.longValue()).orElseThrow();
        assertThat(member.getLoginId()).isEqualTo("member01");
        assertThat(member.getNickname()).isEqualTo("한글닉네임");
        assertThat(member.getPassword()).isNotEqualTo("password123!");
        assertThat(passwordEncoder.matches("password123!", member.getPassword())).isTrue();
        assertThat(member.getCreatedAt()).isNotNull();
        assertThat(member.getUpdatedAt()).isNotNull();
    }

    @Test
    void signupRejectsExistingNickname() throws Exception {
        saveMember("member01", "에코");

        mockMvc.perform(post("/api/members/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody("member02", "에코")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBER409_2"));
    }

    @Test
    void signupTranslatesH2NicknameUniqueViolationAfterPrecheck() throws Exception {
        saveMember("member01", "에코");
        doReturn(false).when(memberRepository).existsByNickname("에코");

        mockMvc.perform(post("/api/members/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody("member02", "에코")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBER409_2"));
    }

    private void saveMember(String loginId, String nickname) {
        memberRepository.saveAndFlush(new Member(loginId, passwordEncoder.encode("password123!"), nickname));
    }

    private static String signupBody(String loginId, String nickname) {
        return """
                {"loginId":"%s","password":"password123!","passwordConfirm":"password123!","nickname":"%s",
                 "ageOver14":true,"termsAgreed":true,"privacyAgreed":true,"facePhotoAgreed":true}
                """.formatted(loginId, nickname);
    }
}
