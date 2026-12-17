package org.example.facenack.domain.post.dto;

/**
 * 게시물 작성자 (명세 4-2, 4-3 의 {@code writer}).
 *
 * <p>{@code memberId} 를 함께 내려주므로 프론트가 로그인한 회원과 비교해 내 글인지 판단할 수 있다.
 * 서버가 {@code isMine} 을 따로 계산해 주지 않는 것은 그래서다.
 */
public record WriterResponse(Long memberId, String nickname) {
}
