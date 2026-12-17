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
        assertThat(request.limit()).isEqualTo(12);
        assertThat(request.offset()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"likes, LIKES", "latest, LATEST", "LIKES, LIKES", "Latest, LATEST"})
    void parsesSortIgnoringCase(String sort, PostSortType expected) {
        assertThat(new PostListRequest(sort, null, null).sortType()).isEqualTo(expected);
    }

    /** 「더 보기」를 누를 때마다 offset 이 size 만큼 움직여야 같은 글이 또 나오거나 빠지지 않는다. */
    @ParameterizedTest
    @CsvSource({"0, 12, 0", "1, 12, 12", "2, 12, 24", "3, 9, 27"})
    void offsetIsPageTimesSize(int page, int size, int expectedOffset) {
        PostListRequest request = new PostListRequest(null, page, size);

        assertThat(request.limit()).isEqualTo(size);
        assertThat(request.offset()).isEqualTo(expectedOffset);
    }

    @Test
    void usesDefaultSizeWhenOnlyPageIsGiven() {
        assertThat(new PostListRequest(null, 2, null).offset()).isEqualTo(24);
    }
}
