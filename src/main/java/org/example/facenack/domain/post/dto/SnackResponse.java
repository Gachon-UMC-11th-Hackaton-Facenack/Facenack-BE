package org.example.facenack.domain.post.dto;

/**
 * 게시물에 붙는 과자상 정보 (명세 4-2, 4-3 의 {@code snack}).
 *
 * <p>과자 단독 조회(2-1)의 응답에는 이미지와 설명도 들어가지만, 커뮤니티 카드에는 이름만 보인다.
 */
public record SnackResponse(Long snackId, String name) {
}
