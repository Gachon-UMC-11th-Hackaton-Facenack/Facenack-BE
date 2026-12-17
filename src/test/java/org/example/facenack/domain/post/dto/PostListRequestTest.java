package org.example.facenack.domain.post.dto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class PostListRequestTest {

    @Test
    void appliesDefaultsWhenAllParametersAreMissing() {
        PostListRequest request = new PostListRequest(null, null, null);

        assertThat(request.sortType()).isEqualTo(PostSortType.LIKES);
        assertThat(request.offsetOrDefault()).isZero();
        assertThat(request.limitOrDefault()).isEqualTo(12);
    }

    @ParameterizedTest
    @CsvSource({"likes, LIKES", "latest, LATEST", "LIKES, LIKES", "Latest, LATEST"})
    void parsesSortIgnoringCase(String sort, PostSortType expected) {
        assertThat(new PostListRequest(sort, null, null).sortType()).isEqualTo(expected);
    }

    /**
     * 08 좋아요순은 첫 화면 9개, 「더 보기」부터 12개씩이다. 받은 값을 그대로 넘기지 않고 서버가
     * 페이지 번호로 계산하면 두 번째 요청이 9 가 아니라 12 에서 시작해 글 3개가 빠진다.
     */
    @ParameterizedTest
    @CsvSource({"0, 9", "9, 12", "21, 12", "33, 12"})
    void passesOffsetAndLimitThroughUnchanged(int offset, int limit) {
        PostListRequest request = new PostListRequest("likes", offset, limit);

        assertThat(request.offsetOrDefault()).isEqualTo(offset);
        assertThat(request.limitOrDefault()).isEqualTo(limit);
    }

    @Test
    void usesDefaultLimitWhenOnlyOffsetIsGiven() {
        PostListRequest request = new PostListRequest(null, 9, null);

        assertThat(request.offsetOrDefault()).isEqualTo(9);
        assertThat(request.limitOrDefault()).isEqualTo(12);
    }
}
