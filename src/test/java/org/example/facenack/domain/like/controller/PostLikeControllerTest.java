package org.example.facenack.domain.like.controller;

import org.example.facenack.domain.like.dto.PostLikeResponse;
import org.example.facenack.domain.like.service.PostLikeService;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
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

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PostLikeController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtTokenProvider.class})
@ActiveProfiles("test")
class PostLikeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private PostLikeService postLikeService;

    /** 등록도 201 이 아니라 200 이다. 명세 6-1 이 바뀐 좋아요 수를 함께 내려주는 형태다. */
    @Test
    void likeReturnsOkWithUpdatedCount() throws Exception {
        when(postLikeService.like(5L, 42L)).thenReturn(new PostLikeResponse(true, 13));

        mockMvc.perform(post("/api/posts/5/likes").header("Authorization", bearer(42L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data.liked").value(true))
                .andExpect(jsonPath("$.data.likeCount").value(13));

        verify(postLikeService).like(5L, 42L);
    }

    @Test
    void likeReturnsConflictWhenAlreadyLiked() throws Exception {
        when(postLikeService.like(5L, 42L)).thenThrow(new CustomException(ErrorCode.ALREADY_LIKED));

        mockMvc.perform(post("/api/posts/5/likes").header("Authorization", bearer(42L)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LIKE409"));
    }

    @Test
    void likeReturnsNotFoundForMissingPost() throws Exception {
        when(postLikeService.like(5L, 42L)).thenThrow(new CustomException(ErrorCode.POST_NOT_FOUND));

        mockMvc.perform(post("/api/posts/5/likes").header("Authorization", bearer(42L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST404"));
    }

    @Test
    void unlikeReturnsOkWithUpdatedCount() throws Exception {
        when(postLikeService.unlike(5L, 42L)).thenReturn(new PostLikeResponse(false, 12));

        mockMvc.perform(delete("/api/posts/5/likes").header("Authorization", bearer(42L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.liked").value(false))
                .andExpect(jsonPath("$.data.likeCount").value(12));
    }

    @Test
    void unlikeReturnsNotFoundWhenNeverLiked() throws Exception {
        when(postLikeService.unlike(5L, 42L)).thenThrow(new CustomException(ErrorCode.LIKE_NOT_FOUND));

        mockMvc.perform(delete("/api/posts/5/likes").header("Authorization", bearer(42L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("LIKE404"));
    }

    /** 좋아요는 누가 눌렀는지가 핵심이라 비로그인은 막힌다. 목록·상세와 다른 점이다. */
    @Test
    void likeRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/posts/5/likes"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(postLikeService);
    }

    @Test
    void unlikeRequiresAuthentication() throws Exception {
        mockMvc.perform(delete("/api/posts/5/likes"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(postLikeService);
    }

    private String bearer(long memberId) {
        return "Bearer " + jwtTokenProvider.createAccessToken(memberId);
    }
}
