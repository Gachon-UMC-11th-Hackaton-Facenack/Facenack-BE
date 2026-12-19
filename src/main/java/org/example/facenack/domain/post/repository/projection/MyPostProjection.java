package org.example.facenack.domain.post.repository.projection;

import java.time.LocalDateTime;

public interface MyPostProjection {

    Long getPostId();

    Long getSnackId();

    String getSnackName();

    String getResultImageUrl();

    int getLikeCount();

    int getCommentCount();

    LocalDateTime getCreatedAt();
}
