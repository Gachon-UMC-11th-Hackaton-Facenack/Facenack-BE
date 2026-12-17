package org.example.facenack.domain.comment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 댓글 작성 요청 (와이어프레임 09 하단 입력창).
 *
 * <p>500자 제한은 {@code comment.content} 컬럼 길이와 같다. 여기서 막지 않으면 DB 에서
 * 잘리거나 에러가 나므로 두 곳의 값을 항상 같이 맞춰야 한다.
 */
public record CommentCreateRequest(

        @NotBlank(message = "댓글 내용은 필수입니다.")
        @Size(max = 500, message = "댓글은 500자 이하여야 합니다.")
        String content
) {
}
