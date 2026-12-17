package org.example.facenack.domain.post.dto;

import java.time.LocalDateTime;
import java.util.List;

public record MyPostsResponse(List<MyPostResponse> content, long totalElements) {

    public record MyPostResponse(
            Long postId,
            SnackResponse snack,
            String resultImageUrl,
            int likeCount,
            int commentCount,
            LocalDateTime createdAt
    ) {
    }

    public record SnackResponse(Long snackId, String name) {
    }
}
