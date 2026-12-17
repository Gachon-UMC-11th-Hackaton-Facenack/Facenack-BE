package org.example.facenack.domain.post.dto;

import tools.jackson.databind.ObjectMapper;
import org.example.facenack.domain.post.repository.projection.PostDetailProjection;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class PostDetailResponseTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 12, 17, 9, 30);

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Jackson 은 boolean 게터의 is 접두사를 떼는 경우가 있어 {@code isMine} 이 {@code mine} 으로 나갈 수 있다.
     * 프론트가 읽는 키라 조용히 바뀌면 바로 깨진다.
     */
    @Test
    void keepsIsPrefixOnBooleanJsonKeys() {
        PostDetailResponse response = new PostDetailResponse(
                1L, 2L, "초코버섯상", "리오", "https://example.com/a.png", "뽑힌 이유",
                3, 4, true, true, CREATED_AT);

        String json = objectMapper.writeValueAsString(response);

        assertThat(json).contains("\"isLiked\":true", "\"isMine\":true");
        assertThat(json).doesNotContain("\"liked\"", "\"mine\"");
    }

    @Test
    void marksPostAsMineWhenViewerIsTheAuthor() {
        PostDetailResponse response = PostDetailResponse.of(projectionOfMember(7L), 7L, false);

        assertThat(response.isMine()).isTrue();
        assertThat(response.isLiked()).isFalse();
    }

    @Test
    void isNotMineForAnotherMemberOrAnonymousViewer() {
        assertThat(PostDetailResponse.of(projectionOfMember(7L), 8L, false).isMine()).isFalse();
        assertThat(PostDetailResponse.of(projectionOfMember(7L), null, false).isMine()).isFalse();
    }

    private PostDetailProjection projectionOfMember(Long memberId) {
        return new PostDetailProjection() {
            public Long getPostId() { return 1L; }
            public Long getMemberId() { return memberId; }
            public Long getSnackId() { return 2L; }
            public String getSnackName() { return "초코버섯상"; }
            public String getNickname() { return "리오"; }
            public String getResultImageUrl() { return "https://example.com/a.png"; }
            public String getContent() { return "뽑힌 이유"; }
            public int getLikeCount() { return 3; }
            public int getCommentCount() { return 4; }
            public LocalDateTime getCreatedAt() { return CREATED_AT; }
        };
    }
}
