package org.example.facenack.domain.post.controller;

import org.example.facenack.domain.post.dto.PostCreateResponse;
import org.example.facenack.domain.post.dto.PostDetailResponse;
import org.example.facenack.domain.post.dto.PostListRequest;
import org.example.facenack.domain.post.dto.PostListResponse;
import org.example.facenack.domain.post.dto.PostSortType;
import org.example.facenack.domain.post.dto.SnackResponse;
import org.example.facenack.domain.post.dto.WriterResponse;
import org.example.facenack.domain.post.service.PostCreateService;
import org.example.facenack.domain.post.service.PostService;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.example.facenack.global.security.JwtConfig;
import org.example.facenack.global.security.JwtTokenProvider;
import org.example.facenack.global.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PostController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtTokenProvider.class})
@ActiveProfiles("test")
class PostControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private PostService postService;

    @MockitoBean
    private PostCreateService postCreateService;

    // ------------------------------------------------------------------
    // 목록
    // ------------------------------------------------------------------

    /** 비로그인도 목록을 볼 수 있어야 한다. 서비스에는 viewerId 가 null 로 가야 한다. */
    @Test
    void listIsOpenToAnonymousAndPassesNullViewer() throws Exception {
        when(postService.getPosts(any(PostListRequest.class), isNull())).thenReturn(emptyPage());

        mockMvc.perform(get("/api/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isSuccess").value(true))
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data.content").isArray());
    }

    /** 파라미터를 하나도 안 주면 명세 4-2 의 기본값(like, 0, 9)이 쓰여야 한다. */
    @Test
    void listWithoutParametersUsesSpecDefaults() throws Exception {
        when(postService.getPosts(any(PostListRequest.class), isNull())).thenReturn(emptyPage());

        mockMvc.perform(get("/api/posts")).andExpect(status().isOk());

        ArgumentCaptor<PostListRequest> captor = ArgumentCaptor.forClass(PostListRequest.class);
        verify(postService).getPosts(captor.capture(), isNull());
        PostListRequest request = captor.getValue();
        assertThat(request.sortType()).isEqualTo(PostSortType.LIKE);
        assertThat(request.offsetOrDefault()).isZero();
        assertThat(request.limitOrDefault()).isEqualTo(9);
    }

    @Test
    void listBindsQueryParameters() throws Exception {
        when(postService.getPosts(any(PostListRequest.class), isNull())).thenReturn(emptyPage());

        mockMvc.perform(get("/api/posts").param("sort", "latest").param("offset", "9").param("limit", "12"))
                .andExpect(status().isOk());

        ArgumentCaptor<PostListRequest> captor = ArgumentCaptor.forClass(PostListRequest.class);
        verify(postService).getPosts(captor.capture(), isNull());
        assertThat(captor.getValue().sortType()).isEqualTo(PostSortType.LATEST);
        assertThat(captor.getValue().offsetOrDefault()).isEqualTo(9);
        assertThat(captor.getValue().limitOrDefault()).isEqualTo(12);
    }

    /** 로그인 상태면 토큰의 memberId 가 서비스로 넘어가야 liked 를 채울 수 있다. */
    @Test
    void listPassesMemberIdWhenAuthenticated() throws Exception {
        when(postService.getPosts(any(PostListRequest.class), eq(42L))).thenReturn(emptyPage());

        mockMvc.perform(get("/api/posts").header("Authorization", bearer(42L)))
                .andExpect(status().isOk());

        verify(postService).getPosts(any(PostListRequest.class), eq(42L));
    }

    @Test
    void listRejectsUnknownSort() throws Exception {
        mockMvc.perform(get("/api/posts").param("sort", "popular"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_1"))
                .andExpect(jsonPath("$.data.sort").exists());

        verifyNoInteractions(postService);
    }

    @Test
    void listRejectsLimitAboveMaximum() throws Exception {
        mockMvc.perform(get("/api/posts").param("limit", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_1"));

        verifyNoInteractions(postService);
    }

    @Test
    void listRejectsNegativeOffset() throws Exception {
        mockMvc.perform(get("/api/posts").param("offset", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_1"));

        verifyNoInteractions(postService);
    }

    // ------------------------------------------------------------------
    // 상세
    // ------------------------------------------------------------------

    @Test
    void detailIsOpenToAnonymous() throws Exception {
        when(postService.getPost(eq(5L), isNull())).thenReturn(detail());

        mockMvc.perform(get("/api/posts/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.postId").value(5))
                .andExpect(jsonPath("$.data.writer.memberId").value(1))
                .andExpect(jsonPath("$.data.snack.name").value("새우깡"))
                .andExpect(jsonPath("$.data.liked").value(false))
                .andExpect(jsonPath("$.data.isMine").doesNotExist());
    }

    @Test
    void detailReturnsNotFoundForMissingPost() throws Exception {
        when(postService.getPost(eq(5L), isNull()))
                .thenThrow(new CustomException(ErrorCode.POST_NOT_FOUND));

        mockMvc.perform(get("/api/posts/5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST404"));
    }

    /** 숨겨진 글은 없는 글과 다른 코드로 내려가야 한다. 프론트가 전용 화면을 띄운다. */
    @Test
    void detailReturnsBlindedCodeForHiddenPost() throws Exception {
        when(postService.getPost(eq(5L), isNull()))
                .thenThrow(new CustomException(ErrorCode.POST_BLINDED));

        mockMvc.perform(get("/api/posts/5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST404_1"))
                .andExpect(jsonPath("$.message").value("신고가 많이 들어와 숨겨진 게시물이에요."));
    }

    @Test
    void detailRejectsNonNumericPostId() throws Exception {
        mockMvc.perform(get("/api/posts/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_2"));
    }

    // ------------------------------------------------------------------
    // 삭제
    // ------------------------------------------------------------------

    @Test
    void deleteRequiresAuthentication() throws Exception {
        mockMvc.perform(delete("/api/posts/5"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(postService);
    }

    @Test
    void deleteReturnsOkWithoutBody() throws Exception {
        doNothing().when(postService).deletePost(5L, 42L);

        mockMvc.perform(delete("/api/posts/5").header("Authorization", bearer(42L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data").doesNotExist());

        verify(postService).deletePost(5L, 42L);
    }

    @Test
    void deleteReturnsForbiddenForSomeoneElsesPost() throws Exception {
        doThrow(new CustomException(ErrorCode.POST_FORBIDDEN)).when(postService).deletePost(5L, 42L);

        mockMvc.perform(delete("/api/posts/5").header("Authorization", bearer(42L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("POST403"));
    }

    // ------------------------------------------------------------------
    // 작성
    // ------------------------------------------------------------------

    @Test
    void createReturnsCreatedWithPostId() throws Exception {
        when(postCreateService.create(10L, 42L)).thenReturn(new PostCreateResponse(5L));

        mockMvc.perform(post("/api/posts").header("Authorization", bearer(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"generationId":10,"postingAgreed":true}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isSuccess").value(true))
                .andExpect(jsonPath("$.code").value("COMMON201"))
                .andExpect(jsonPath("$.data.postId").value(5));
    }

    /** 비로그인은 서비스까지 가지 않고 보안 필터에서 막혀야 한다. */
    @Test
    void createRequiresLogin() throws Exception {
        mockMvc.perform(post("/api/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"generationId":10,"postingAgreed":true}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("COMMON401"));

        verifyNoInteractions(postCreateService);
    }

    /** 07 게시 동의 모달에서 동의하지 않았으면 작성할 수 없다. */
    @Test
    void createRejectsWhenPostingNotAgreed() throws Exception {
        mockMvc.perform(post("/api/posts").header("Authorization", bearer(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"generationId":10,"postingAgreed":false}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_1"))
                .andExpect(jsonPath("$.data.postingAgreed").exists());

        verifyNoInteractions(postCreateService);
    }

    @Test
    void createRejectsMissingGenerationId() throws Exception {
        mockMvc.perform(post("/api/posts").header("Authorization", bearer(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"postingAgreed":true}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_1"))
                .andExpect(jsonPath("$.data.generationId").exists());

        verifyNoInteractions(postCreateService);
    }

    @Test
    void createReturnsNotFoundForUnknownGeneration() throws Exception {
        when(postCreateService.create(10L, 42L))
                .thenThrow(new CustomException(ErrorCode.GENERATION_NOT_FOUND));

        mockMvc.perform(post("/api/posts").header("Authorization", bearer(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"generationId":10,"postingAgreed":true}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GEN404"));
    }

    @Test
    void createReturnsForbiddenForSomeoneElsesGeneration() throws Exception {
        when(postCreateService.create(10L, 42L))
                .thenThrow(new CustomException(ErrorCode.GENERATION_FORBIDDEN));

        mockMvc.perform(post("/api/posts").header("Authorization", bearer(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"generationId":10,"postingAgreed":true}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GEN403"));
    }

    @Test
    void createReturnsConflictWhenGenerationAlreadyPosted() throws Exception {
        when(postCreateService.create(10L, 42L))
                .thenThrow(new CustomException(ErrorCode.ALREADY_POSTED));

        mockMvc.perform(post("/api/posts").header("Authorization", bearer(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"generationId":10,"postingAgreed":true}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GEN409"));
    }

    // ------------------------------------------------------------------

    private String bearer(long memberId) {
        return "Bearer " + jwtTokenProvider.createAccessToken(memberId);
    }

    private static PostListResponse emptyPage() {
        return new PostListResponse(List.of(), 0, 9, 0, false);
    }

    private static PostDetailResponse detail() {
        return new PostDetailResponse(5L,
                new WriterResponse(1L, "과자왕"),
                new SnackResponse(1L, "새우깡"),
                "https://example.com/generation/10.png",
                "저는 새우깡 상이래요",
                12, 3, false,
                LocalDateTime.of(2026, 12, 15, 17, 14, 3));
    }
}
