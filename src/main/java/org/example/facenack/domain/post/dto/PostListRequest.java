package org.example.facenack.domain.post.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/**
 * 커뮤니티 목록 조회 조건 (명세 4-2).
 *
 * <p>{@code GET /api/posts?sort=like&offset=0&limit=9}. 세 값 모두 생략할 수 있다.
 *
 * <p>페이지 번호 대신 {@code offset} 을 받는다. 08 은 첫 화면이 9개(1위 큰 카드 1 + 작은 카드 8)이고
 * 「더 보기」부터 12개씩 붙어서, 한 번에 받는 개수가 중간에 바뀐다. {@code 페이지 번호 × 개수} 로는
 * 두 번째 요청의 시작 위치가 9가 아니라 12로 계산돼 게시물 3개가 건너뛰어진다.
 *
 * <p>정렬 값을 {@link PostSortType} 으로 바로 받지 않고 문자열로 받는 이유는, 잘못된 값이 들어왔을 때
 * 타입 변환 실패가 아니라 검증 실패로 처리돼 한글 메시지가 나가고 대소문자를 가리지 않아도 돼서다.
 */
public record PostListRequest(

        @Pattern(regexp = "(?i)(like|latest)", message = "정렬 기준은 like 또는 latest 여야 합니다.")
        String sort,

        @Min(value = 0, message = "조회 시작 위치는 0 이상이어야 합니다.")
        Integer offset,

        @Min(value = 1, message = "조회 개수는 1 이상이어야 합니다.")
        @Max(value = 50, message = "조회 개수는 50 이하여야 합니다.")
        Integer limit
) {

    private static final PostSortType DEFAULT_SORT = PostSortType.LIKE;
    private static final int DEFAULT_OFFSET = 0;

    /** 명세 4-2 의 기본값. 첫 화면 9개(1위 큰 카드 1 + 작은 카드 8) */
    private static final int DEFAULT_LIMIT = 9;

    public PostSortType sortType() {
        return sort == null ? DEFAULT_SORT : PostSortType.valueOf(sort.toUpperCase());
    }

    public int offsetOrDefault() {
        return offset == null ? DEFAULT_OFFSET : offset;
    }

    public int limitOrDefault() {
        return limit == null ? DEFAULT_LIMIT : limit;
    }
}
