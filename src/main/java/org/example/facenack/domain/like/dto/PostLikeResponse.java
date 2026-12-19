package org.example.facenack.domain.like.dto;

/**
 * 좋아요 등록·취소 응답 (명세 6-1, 6-2).
 *
 * <p>바뀐 좋아요 수를 같이 내려준다. 프론트가 화면의 숫자를 직접 +1/-1 하면, 그 사이에 다른 사람이
 * 누른 만큼 실제 값과 어긋난다. 서버가 들고 있는 값을 주는 편이 정확하다.
 */
public record PostLikeResponse(boolean liked, int likeCount) {
}
