package org.example.facenack.domain.auth;

import com.jayway.jsonpath.JsonPath;
import org.example.facenack.domain.auth.dto.MemberLoginRequest;
import org.example.facenack.domain.auth.dto.MemberLoginResponse;
import org.example.facenack.domain.member.entity.Member;
import org.example.facenack.domain.member.repository.MemberRepository;
import org.example.facenack.domain.post.dto.PostListRequest;
import org.example.facenack.domain.post.dto.PostListResponse;
import org.example.facenack.domain.post.service.PostService;
import org.example.facenack.global.security.JwtConfig;
import org.example.facenack.global.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private PostService postService;

    @Test
    void loginIssuesOneHourTokenAndAllowsMeAndLogout() throws Exception {
        Member member = saveMember();

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"loginId":"facenack01","password":"password1234"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data.memberId").value(member.getMemberId()))
                .andExpect(jsonPath("$.data.nickname").value("과자왕"))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(header().doesNotExist("Set-Cookie"))
                .andReturn();

        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.data.accessToken");
        Jwt jwt = jwtDecoder.decode(token);
        assertThat(jwt.getSubject()).isEqualTo(member.getMemberId().toString());
        assertThat(jwt.getExpiresAt()).isEqualTo(jwt.getIssuedAt().plusSeconds(3600));
        assertThat(jwt.getClaims()).doesNotContainKeys("password", "nickname", "loginId");

        mockMvc.perform(get("/api/members/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data.memberId").value(member.getMemberId()))
                .andExpect(jsonPath("$.data.loginId").value("facenack01"))
                .andExpect(jsonPath("$.data.nickname").value("과자왕"))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data").isEmpty());

        mockMvc.perform(get("/api/members/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"wrong-password", "missing-member"})
    void loginRejectsIncorrectCredentialsWithSameCode(String scenario) throws Exception {
        saveMember();
        String loginId = scenario.equals("missing-member") ? "missing01" : "facenack01";

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"loginId":"%s","password":"wrongPassword1234"}
                                """.formatted(loginId)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.isSuccess").value(false))
                .andExpect(jsonPath("$.code").value("MEMBER401"))
                .andExpect(jsonPath("$.data.accessToken").doesNotExist());
    }

    @Test
    void protectedRoutesRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/members/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("COMMON401"));
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("COMMON401"));
        mockMvc.perform(post("/api/posts"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("COMMON401"));
    }

    @Test
    void expiredAndTamperedTokensAreRejected() throws Exception {
        Member member = saveMember();
        Instant now = Instant.now();
        JwtClaimsSet expiredClaims = JwtClaimsSet.builder().issuer(JwtConfig.ISSUER)
                .subject(member.getMemberId().toString()).issuedAt(now.minusSeconds(7200))
                .expiresAt(now.minusSeconds(3600)).build();
        String expiredToken = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), expiredClaims)).getTokenValue();
        String token = jwtTokenProvider.createAccessToken(member.getMemberId());
        int signatureStart = token.lastIndexOf('.') + 1;
        char changedCharacter = token.charAt(signatureStart) == 'A' ? 'B' : 'A';
        String tamperedToken = token.substring(0, signatureStart) + changedCharacter + token.substring(signatureStart + 1);

        for (String invalidToken : new String[]{expiredToken, tamperedToken, "malformed-token"}) {
            mockMvc.perform(get("/api/members/me").header("Authorization", "Bearer " + invalidToken))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("COMMON401"));
        }
    }

    @Test
    void publicPostReceivesOptionalAuthenticatedMember() throws Exception {
        PostListResponse empty = new PostListResponse(List.of(), 0, 9, 0, false);
        when(postService.getPosts(any(PostListRequest.class), isNull())).thenReturn(empty);
        when(postService.getPosts(any(PostListRequest.class), eq(1L))).thenReturn(empty);

        mockMvc.perform(get("/api/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isSuccess").value(true));
        verify(postService).getPosts(any(PostListRequest.class), isNull());

        String token = jwtTokenProvider.createAccessToken(1L);
        mockMvc.perform(get("/api/posts").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        verify(postService).getPosts(any(PostListRequest.class), eq(1L));
    }

    @Test
    void corsAllowsOnlyConfiguredOrigin() throws Exception {
        mockMvc.perform(options("/api/members/me").header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
        mockMvc.perform(options("/api/members/me").header("Origin", "https://untrusted.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void loginDtosRedactPasswordAndToken() {
        assertThat(new MemberLoginRequest("facenack01", "secretPassword1234").toString())
                .contains("[REDACTED]").doesNotContain("secretPassword1234");
        assertThat(new MemberLoginResponse(1L, "과자왕", "secret-token-value").toString())
                .contains("[REDACTED]").doesNotContain("secret-token-value");
    }

    private Member saveMember() {
        return memberRepository.saveAndFlush(new Member("facenack01", passwordEncoder.encode("password1234"), "과자왕"));
    }
}
