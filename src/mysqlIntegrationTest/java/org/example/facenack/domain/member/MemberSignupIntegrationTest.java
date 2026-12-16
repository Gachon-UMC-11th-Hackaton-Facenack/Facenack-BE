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

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://127.0.0.1:3306/facenack_test",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true",
        "spring.flyway.url=jdbc:mysql://127.0.0.1:3306/facenack_test",
        "spring.flyway.default-schema=facenack_test",
        "spring.flyway.schemas=facenack_test"
})
@AutoConfigureMockMvc
@ActiveProfiles("mysql-test")
@Transactional
class MemberSignupIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoSpyBean
    private MemberRepository memberRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void signupPersistsMemberWithHashAndAuditFields() throws Exception {
        String loginId = newLoginId();
        String nickname = newNickname();

        MvcResult result = mockMvc.perform(post("/api/members/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody(loginId, nickname)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("COMMON201"))
                .andExpect(jsonPath("$.data.memberId").isNumber())
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andReturn();

        Number memberId = JsonPath.read(result.getResponse().getContentAsString(), "$.data.memberId");
        Member member = memberRepository.findById(memberId.longValue()).orElseThrow();
        assertThat(member.getLoginId()).isEqualTo(loginId);
        assertThat(member.getNickname()).isEqualTo(nickname);
        assertThat(member.getPassword()).isNotEqualTo("password123!").hasSize(60);
        assertThat(passwordEncoder.matches("password123!", member.getPassword())).isTrue();
        assertThat(member.getCreatedAt()).isNotNull();
        assertThat(member.getUpdatedAt()).isNotNull();
    }

    @Test
    void signupRejectsExistingLoginId() throws Exception {
        String loginId = newLoginId();
        saveMember(loginId);

        mockMvc.perform(post("/api/members/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody(loginId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBER409"));
    }

    @Test
    void signupReturnsConflictWhenDatabaseDetectsDuplicateAfterPrecheck() throws Exception {
        String loginId = newLoginId();
        saveMember(loginId);
        doReturn(false).when(memberRepository).existsByLoginId(loginId);

        mockMvc.perform(post("/api/members/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody(loginId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBER409"));
    }

    @Test
    void signupRejectsExistingNickname() throws Exception {
        String nickname = newNickname();
        saveMember(newLoginId(), nickname);

        mockMvc.perform(post("/api/members/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody(newLoginId(), nickname)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBER409_2"))
                .andExpect(jsonPath("$.message").value("이미 사용 중인 닉네임입니다."));
    }

    @Test
    void signupReturnsNicknameConflictWhenDatabaseDetectsDuplicateAfterPrecheck() throws Exception {
        String nickname = newNickname();
        saveMember(newLoginId(), nickname);
        doReturn(false).when(memberRepository).existsByNickname(nickname);

        mockMvc.perform(post("/api/members/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody(newLoginId(), nickname)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBER409_2"));
    }

    @Test
    void signupReturnsLoginIdConflictWhenBothFieldsAreDuplicated() throws Exception {
        String loginId = newLoginId();
        String nickname = newNickname();
        saveMember(loginId, nickname);

        mockMvc.perform(post("/api/members/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody(loginId, nickname)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBER409"));
    }

    @Test
    void checkLoginIdReturnsTrueForAvailableId() throws Exception {
        mockMvc.perform(get("/api/members/check-login-id").param("loginId", newLoginId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data.available").value(true));
    }

    @Test
    void checkLoginIdReturnsFalseForExistingId() throws Exception {
        String loginId = newLoginId();
        saveMember(loginId);

        mockMvc.perform(get("/api/members/check-login-id").param("loginId", loginId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data.available").value(false));
    }

    private void saveMember(String loginId) {
        saveMember(loginId, newNickname());
    }

    private void saveMember(String loginId, String nickname) {
        memberRepository.saveAndFlush(new Member(loginId, passwordEncoder.encode("password123!"), nickname));
    }

    private static String newLoginId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    private static String newNickname() {
        return "에코" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private static String signupBody(String loginId) {
        return signupBody(loginId, newNickname());
    }

    private static String signupBody(String loginId, String nickname) {
        return """
                {"loginId":"%s","password":"password123!","passwordConfirm":"password123!","nickname":"%s",
                 "ageOver14":true,"termsAgreed":true,"privacyAgreed":true,"facePhotoAgreed":true}
                """.formatted(loginId, nickname);
    }
}
