package org.example.facenack.domain.comment.controller;

import org.example.facenack.domain.comment.dto.CommentCreateRequest;
import org.example.facenack.domain.comment.dto.CommentCreateResponse;
import org.example.facenack.domain.comment.dto.CommentListResponse;
import org.example.facenack.domain.comment.dto.CommentResponse;
import org.example.facenack.domain.comment.service.CommentService;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.example.facenack.global.security.JwtConfig;
import org.example.facenack.global.security.JwtTokenProvider;
import org.example.facenack.global.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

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

@WebMvcTest(CommentController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtTokenProvider.class})
@ActiveProfiles("test")
class CommentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private CommentService commentService;

    // ------------------------------------------------------------------
    // 목록
    // ------------------------------------------------------------------

    @Test
    void commentListIsOpenToAnonymous() throws Exception {
        when(commentService.getComments(eq(5L), isNull())).thenReturn(list());

        mockMvc.perform(get("/api/posts/5/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.data.comments[0].commentId").value(101))
                .andExpect(jsonPath("$.data.comments[0].isMine").value(false))
                .andExpect(jsonPath("$.data.comments[0].memberId").doesNotExist());
    }

    @Test
    void commentListPassesMemberIdWhenAuthenticated() throws Exception {
        when(commentService.getComments(5L, 42L)).thenReturn(list());

        mockMvc.perform(get("/api/posts/5/comments").header("Authorization", bearer(42L)))
                .andExpect(status().isOk());

        verify(commentService).getComments(5L, 42L);
    }

    @Test
    void commentListReturnsNotFoundForMissingPost() throws Exception {
        when(commentService.getComments(eq(5L), isNull()))
                .thenThrow(new CustomException(ErrorCode.POST_NOT_FOUND));

        mockMvc.perform(get("/api/posts/5/comments"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST404"));
    }

    // ------------------------------------------------------------------
    // 작성
    // ------------------------------------------------------------------

    /** 커뮤니티에서 유일하게 201 을 쓰는 곳이다. */
    @Test
    void createCommentReturnsCreated() throws Exception {
        when(commentService.createComment(eq(5L), eq(42L), any(CommentCreateRequest.class)))
                .thenReturn(new CommentCreateResponse(7L));

        mockMvc.perform(post("/api/posts/5/comments")
                        .header("Authorization", bearer(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"진짜 닮았다 ㅋㅋㅋ\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("COMMON201"))
                .andExpect(jsonPath("$.data.commentId").value(7));
    }

    @Test
    void createCommentRejectsBlankContent() throws Exception {
        mockMvc.perform(post("/api/posts/5/comments")
                        .header("Authorization", bearer(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_1"))
                .andExpect(jsonPath("$.data.content").exists());

        verifyNoInteractions(commentService);
    }

    /** 500자는 comment.content 컬럼 길이와 같다. 넘치면 DB 가 아니라 여기서 막아야 한다. */
    @Test
    void createCommentRejectsContentOverFiveHundred() throws Exception {
        mockMvc.perform(post("/api/posts/5/comments")
                        .header("Authorization", bearer(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + "가".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_1"));

        verifyNoInteractions(commentService);
    }

    @Test
    void createCommentRejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/posts/5/comments")
                        .header("Authorization", bearer(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON400_4"));
    }

    @Test
    void createCommentRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/posts/5/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"진짜 닮았다\"}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(commentService);
    }

    // ------------------------------------------------------------------
    // 삭제
    // ------------------------------------------------------------------

    @Test
    void deleteCommentReturnsOkWithoutBody() throws Exception {
        doNothing().when(commentService).deleteComment(7L, 42L);

        mockMvc.perform(delete("/api/comments/7").header("Authorization", bearer(42L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data").doesNotExist());

        verify(commentService).deleteComment(7L, 42L);
    }

    @Test
    void deleteCommentReturnsForbiddenForSomeoneElses() throws Exception {
        doThrow(new CustomException(ErrorCode.COMMENT_FORBIDDEN))
                .when(commentService).deleteComment(7L, 42L);

        mockMvc.perform(delete("/api/comments/7").header("Authorization", bearer(42L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("COMMENT403"));
    }

    @Test
    void deleteCommentReturnsNotFoundForMissingComment() throws Exception {
        doThrow(new CustomException(ErrorCode.COMMENT_NOT_FOUND))
                .when(commentService).deleteComment(7L, 42L);

        mockMvc.perform(delete("/api/comments/7").header("Authorization", bearer(42L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COMMENT404"));
    }

    @Test
    void deleteCommentRequiresAuthentication() throws Exception {
        mockMvc.perform(delete("/api/comments/7"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(commentService);
    }

    // ------------------------------------------------------------------

    private String bearer(long memberId) {
        return "Bearer " + jwtTokenProvider.createAccessToken(memberId);
    }

    private static CommentListResponse list() {
        return new CommentListResponse(List.of(new CommentResponse(
                101L, "양파는못먹어", "앞머리가 진짜 초코 갓이네요.", false,
                LocalDateTime.of(2026, 12, 16, 20, 55))), 1);
    }
}
