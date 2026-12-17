package org.example.facenack.domain.post.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/**
 * 커뮤니티 목록 조회 조건 (와이어프레임 08).
 *
 * <p>쿼리 파라미터로 받는다. 세 값 모두 생략할 수 있고, 생략하면 기본값이 쓰인다.
 *
 * <p>정렬 값을 {@link PostSortType} 으로 바로 받지 않고 문자열로 받는 이유는 두 가지다.
 * 잘못된 값이 들어왔을 때 타입 변환 실패가 아니라 검증 실패로 처리돼 사용자에게 한글 메시지가 나가고,
 * 대소문자를 가리지 않아도 된다.
 */
public record PostListRequest(

        @Pattern(regexp = "(?i)(likes|latest)", message = "정렬 기준은 likes 또는 latest 여야 합니다.")
        String sort,

        @Min(value = 0, message = "페이지 번호는 0 이상이어야 합니다.")
        Integer page,

        @Min(value = 1, message = "조회 개수는 1 이상이어야 합니다.")
        @Max(value = 50, message = "조회 개수는 50 이하여야 합니다.")
        Integer size
) {

    private static final PostSortType DEFAULT_SORT = PostSortType.LIKES;
    private static final int DEFAULT_PAGE = 0;

    /** 와이어프레임 08 의 카드 개수. 확정되면 맞춰야 한다. */
    private static final int DEFAULT_SIZE = 12;

    public PostSortType sortType() {
        return sort == null ? DEFAULT_SORT : PostSortType.valueOf(sort.toUpperCase());
    }

    /** 리포지토리에 그대로 넘기는 값. */
    public int limit() {
        return size == null ? DEFAULT_SIZE : size;
    }

    /** 리포지토리에 그대로 넘기는 값. 「더 보기」를 누를 때마다 page 가 1씩 올라간다. */
    public int offset() {
        return (page == null ? DEFAULT_PAGE : page) * limit();
    }
}
