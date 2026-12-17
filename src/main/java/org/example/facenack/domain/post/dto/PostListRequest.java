package org.example.facenack.domain.post.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/**
 * 커뮤니티 목록 조회 조건 (와이어프레임 08).
 *
 * <p>쿼리 파라미터로 받는다. 세 값 모두 생략할 수 있다.
 *
 * <p>페이지 번호 대신 {@code offset} 을 받는 이유가 있다. 08 은 첫 화면이 9개(1위 큰 카드 1 + 작은
 * 카드 8)이고 「더 보기」부터는 12개씩 붙는다. 한 번에 받는 개수가 중간에 바뀌므로
 * {@code 페이지 번호 × 개수} 로는 시작 위치를 구할 수 없다. 두 번째 요청의 시작은 12가 아니라 9다.
 *
 * <p>몇 개씩 보여줄지는 화면 배치의 문제라 프론트가 정하고, 서버는 "몇 번째부터 몇 개"만 받는다.
 *
 * <p>정렬 값을 {@link PostSortType} 으로 바로 받지 않고 문자열로 받는 이유는, 잘못된 값이 들어왔을 때
 * 타입 변환 실패가 아니라 검증 실패로 처리돼 한글 메시지가 나가고 대소문자를 가리지 않아도 돼서다.
 */
public record PostListRequest(

        @Pattern(regexp = "(?i)(likes|latest)", message = "정렬 기준은 likes 또는 latest 여야 합니다.")
        String sort,

        @Min(value = 0, message = "조회 시작 위치는 0 이상이어야 합니다.")
        Integer offset,

        @Min(value = 1, message = "조회 개수는 1 이상이어야 합니다.")
        @Max(value = 50, message = "조회 개수는 50 이하여야 합니다.")
        Integer limit
) {

    private static final PostSortType DEFAULT_SORT = PostSortType.LIKES;
    private static final int DEFAULT_OFFSET = 0;

    /** 「더 보기」로 붙는 개수(4칸 × 3줄). 첫 화면 9개는 프론트가 직접 보낸다. */
    private static final int DEFAULT_LIMIT = 12;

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
