package org.example.facenack.domain.snack.dto;

import org.example.facenack.domain.snack.entity.SnackGrade;

import java.util.List;

/** 과자 도감 조회 응답. 과자 전체를 snackId 오름차순으로 담고, 수집 여부와 최신 결과 이미지를 함께 준다. */
public record SnackCollectionResponse(
        List<SnackItem> snacks,
        int collectedCount,
        int totalCount,
        int normalCount,
        int rareCount
) {

    /** 수집하지 않은 과자는 resultImageUrl 이 null 이다. */
    public record SnackItem(
            Long snackId,
            String name,
            SnackGrade snackGrade,
            boolean collected,
            String resultImageUrl
    ) {
    }
}
