package org.example.facenack.domain.post.dto;

import org.example.facenack.domain.post.repository.projection.PostDetailProjection;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class PostDetailResponseTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 12, 17, 9, 30);

    private final ObjectMapper objectMapper = new ObjectMapper();

    /** 명세 4-3 의 응답 모양. 키가 하나라도 다르면 프론트에서 undefined 가 되고 에러도 나지 않는다. */
    @Test
    void serializesWriterAndSnackAsNestedObjects() {
        String json = objectMapper.writeValueAsString(PostDetailResponse.of(projection(7L), false));

        assertThat(json)
                .contains("\"writer\":{\"memberId\":7,\"nickname\":\"과자왕\"}")
                .contains("\"snack\":{\"snackId\":2,\"name\":\"새우깡\"}")
                .contains("\"liked\":false");
        assertThat(json).doesNotContain("\"isLiked\"", "\"isMine\"", "\"nickname\":\"과자왕\",\"snackId\"");
    }

    /** 내 글인지는 서버가 판단하지 않고, 프론트가 writer.memberId 로 비교한다. */
    @Test
    void exposesWriterMemberIdInsteadOfIsMine() {
        PostDetailResponse response = PostDetailResponse.of(projection(7L), true);

        assertThat(response.writer().memberId()).isEqualTo(7L);
        assertThat(response.liked()).isTrue();
    }

    private PostDetailProjection projection(Long memberId) {
        return new PostDetailProjection() {
            public Long getPostId() { return 1L; }
            public Long getMemberId() { return memberId; }
            public Long getSnackId() { return 2L; }
            public String getSnackName() { return "새우깡"; }
            public String getNickname() { return "과자왕"; }
            public String getResultImageUrl() { return "https://example.com/a.png"; }
            public String getContent() { return "뽑힌 이유"; }
            public int getLikeCount() { return 3; }
            public int getCommentCount() { return 4; }
            public LocalDateTime getCreatedAt() { return CREATED_AT; }
        };
    }
}
