package org.example.facenack.domain.comment.dto;

import tools.jackson.databind.ObjectMapper;
import org.example.facenack.domain.comment.repository.projection.CommentProjection;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CommentResponseTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 12, 17, 9, 30);

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void keepsIsPrefixOnIsMineJsonKey() {
        String json = objectMapper.writeValueAsString(
                new CommentResponse(1L, "리오", "댓글 내용", true, CREATED_AT));

        assertThat(json).contains("\"isMine\":true");
        assertThat(json).doesNotContain("\"mine\"");
    }

    @Test
    void doesNotExposeAuthorMemberId() {
        String json = objectMapper.writeValueAsString(CommentResponse.of(projectionOfMember(7L), 7L));

        assertThat(json).doesNotContain("memberId");
    }

    @Test
    void marksOnlyTheViewersOwnComment() {
        assertThat(CommentResponse.of(projectionOfMember(7L), 7L).isMine()).isTrue();
        assertThat(CommentResponse.of(projectionOfMember(7L), 8L).isMine()).isFalse();
        assertThat(CommentResponse.of(projectionOfMember(7L), null).isMine()).isFalse();
    }

    @Test
    void countsCommentsWithoutPagination() {
        CommentListResponse response = CommentListResponse.of(
                List.of(projectionOfMember(7L), projectionOfMember(8L)), 7L);

        assertThat(response.totalCount()).isEqualTo(2);
        assertThat(response.comments()).extracting(CommentResponse::isMine).containsExactly(true, false);
    }

    private CommentProjection projectionOfMember(Long memberId) {
        return new CommentProjection() {
            public Long getCommentId() { return 1L; }
            public Long getMemberId() { return memberId; }
            public String getNickname() { return "리오"; }
            public String getContent() { return "댓글 내용"; }
            public LocalDateTime getCreatedAt() { return CREATED_AT; }
        };
    }
}
