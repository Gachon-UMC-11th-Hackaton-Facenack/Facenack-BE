package org.example.facenack.domain.generation.dto;

import java.time.LocalDateTime;
import java.util.List;

/** POST /api/generations 응답 (API 명세 3-1). */
public record GenerationCreateResponse(
        Long generationId,
        SnackInfo snack,
        List<Ranking> rankings,
        List<Reason> reasons,
        Messages messages,
        String resultImageUrl,
        LocalDateTime createdAt
) {
    /** snackGrade: NORMAL(일반) / RARE(레어) / BLANK(꽝) */
    public record SnackInfo(Long snackId, String name, String imageUrl, String snackGrade) {}

    /** packageImageUrl: 과자 봉투 사진 URL. 꽝(BLANK)은 봉투가 없어 과자 사진 URL */
    public record Ranking(int rank, Long snackId, String name, int similarity, String packageImageUrl) {}

    public record Reason(String title, String description) {}

    public record Messages(String mild, String spicy) {}
}
