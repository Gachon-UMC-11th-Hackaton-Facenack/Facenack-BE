package org.example.facenack.domain.report.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import org.example.facenack.domain.report.entity.ReportReason;

import java.util.Arrays;

public record ReportRequest(
        @NotBlank(message = "신고 사유는 필수입니다.")
        String reason
) {

    @JsonIgnore
    @AssertTrue(message = "허용되지 않은 신고 사유입니다.")
    public boolean isValidReason() {
        if (reason == null || reason.isBlank()) {
            return true;
        }
        return Arrays.stream(ReportReason.values())
                .anyMatch(reportReason -> reportReason.name().equals(reason));
    }

    public ReportReason toReportReason() {
        return ReportReason.valueOf(reason);
    }
}
