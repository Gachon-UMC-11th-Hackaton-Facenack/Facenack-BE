package org.example.facenack.domain.post.controller;

import org.example.facenack.domain.post.dto.MyPostsResponse;
import org.example.facenack.domain.post.service.MyPostService;
import org.example.facenack.global.security.JwtConfig;
import org.example.facenack.global.security.JwtTokenProvider;
import org.example.facenack.global.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MyPostController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtTokenProvider.class})
@ActiveProfiles("test")
class MyPostControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private MyPostService myPostService;

    @Test
    void authenticatedRequestReturnsPostsForJwtMember() throws Exception {
        MyPostsResponse.MyPostResponse post = new MyPostsResponse.MyPostResponse(
                5L, new MyPostsResponse.SnackResponse(1L, "초코버섯상"),
                "https://example.com/generation/10.png", 128, 12,
                LocalDateTime.of(2026, 12, 17, 12, 0));
        when(myPostService.getMyPosts(42L)).thenReturn(new MyPostsResponse(List.of(post), 1));
        String token = jwtTokenProvider.createAccessToken(42L);

        mockMvc.perform(get("/api/me/posts").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isSuccess").value(true))
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].postId").value(5))
                .andExpect(jsonPath("$.data.content[0].snack.snackId").value(1))
                .andExpect(jsonPath("$.data.content[0].snack.name").value("초코버섯상"))
                .andExpect(jsonPath("$.data.content[0].resultImageUrl").value("https://example.com/generation/10.png"))
                .andExpect(jsonPath("$.data.content[0].likeCount").value(128))
                .andExpect(jsonPath("$.data.content[0].commentCount").value(12))
                .andExpect(jsonPath("$.data.content[0].createdAt").value("2026-12-17T12:00:00"))
                .andExpect(jsonPath("$.data.content[0].memberId").doesNotExist());

        verify(myPostService).getMyPosts(42L);
    }

    @Test
    void authenticatedRequestReturnsEmptyContentWhenNoPostsExist() throws Exception {
        when(myPostService.getMyPosts(42L)).thenReturn(new MyPostsResponse(List.of(), 0));
        String token = jwtTokenProvider.createAccessToken(42L);

        mockMvc.perform(get("/api/me/posts").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(0));

        verify(myPostService).getMyPosts(42L);
    }

    @Test
    void unauthenticatedRequestReturnsCommon401WithoutCallingService() throws Exception {
        mockMvc.perform(get("/api/me/posts"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.isSuccess").value(false))
                .andExpect(jsonPath("$.code").value("COMMON401"));

        verifyNoInteractions(myPostService);
    }
}
