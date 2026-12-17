package org.example.facenack.domain.post.dto;

import org.example.facenack.domain.post.repository.projection.PostDetailProjection;

import java.time.LocalDateTime;

/**
 * 게시물 상세 응답 (명세 4-3, 와이어프레임 09).
 *
 * <p>09 는 내 글과 남의 글에 모두 쓰이고 하단 버튼이 삭제(내 글)와 신고(남의 글)로 갈린다.
 * 서버가 {@code isMine} 을 계산해 주는 대신 {@code writer.memberId} 를 내려주고,
 * 프론트가 로그인한 회원과 비교한다.
 *
 * <p>{@code liked} 는 로그인하지 않았으면 항상 false 다.
 */
public record PostDetailResponse(
        Long postId,
        WriterResponse writer,
        SnackResponse snack,
        String resultImageUrl,
        String content,
        int likeCount,
        int commentCount,
        boolean liked,
        LocalDateTime createdAt
) {

    public static PostDetailResponse of(PostDetailProjection projection, boolean liked) {
        return new PostDetailResponse(
                projection.getPostId(),
                new WriterResponse(projection.getMemberId(), projection.getNickname()),
                new SnackResponse(projection.getSnackId(), projection.getSnackName()),
                projection.getResultImageUrl(),
                projection.getContent(),
                projection.getLikeCount(),
                projection.getCommentCount(),
                liked,
                projection.getCreatedAt()
        );
    }
}
