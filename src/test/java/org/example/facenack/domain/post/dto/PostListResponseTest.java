package org.example.facenack.domain.post.dto;

import org.example.facenack.domain.post.repository.projection.PostSummaryProjection;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PostListResponseTest {

    /** 「더 보기」 버튼을 계속 보여줄지 판단하는 값이라, 틀리면 버튼이 안 사라지거나 일찍 사라진다. */
    @Test
    void hasNextIsFalseOnceEverythingHasBeenSent() {
        PostListResponse firstPage = PostListResponse.of(rows(1L, 2L, 3L), Set.of(), 5, 0, 3);
        PostListResponse lastPage = PostListResponse.of(rows(4L, 5L), Set.of(), 5, 3, 3);

        assertThat(firstPage.hasNext()).isTrue();
        assertThat(lastPage.hasNext()).isFalse();
    }

    @Test
    void hasNextIsFalseWhenThereIsNothingAtAll() {
        assertThat(PostListResponse.of(List.of(), Set.of(), 0, 0, 9).hasNext()).isFalse();
    }

    /** 비로그인은 빈 집합이 들어와 전부 false 가 된다. */
    @Test
    void marksOnlyThePostsTheViewerHasLiked() {
        PostListResponse response = PostListResponse.of(rows(1L, 2L, 3L), Set.of(2L), 3, 0, 9);

        assertThat(response.content()).extracting(PostSummaryResponse::liked)
                .containsExactly(false, true, false);
    }

    @Test
    void echoesBackTheRequestedWindow() {
        PostListResponse response = PostListResponse.of(rows(1L), Set.of(), 42, 9, 12);

        assertThat(response.offset()).isEqualTo(9);
        assertThat(response.limit()).isEqualTo(12);
        assertThat(response.totalElements()).isEqualTo(42);
    }

    private List<PostSummaryProjection> rows(Long... postIds) {
        return List.of(postIds).stream().map(this::row).toList();
    }

    private PostSummaryProjection row(Long postId) {
        return new PostSummaryProjection() {
            public Long getPostId() { return postId; }
            public Long getMemberId() { return 7L; }
            public Long getSnackId() { return 2L; }
            public String getSnackName() { return "새우깡"; }
            public String getNickname() { return "과자왕"; }
            public String getResultImageUrl() { return "https://example.com/a.png"; }
            public int getLikeCount() { return 3; }
            public int getCommentCount() { return 4; }
            public LocalDateTime getCreatedAt() { return LocalDateTime.of(2026, 12, 17, 9, 30); }
        };
    }
}
