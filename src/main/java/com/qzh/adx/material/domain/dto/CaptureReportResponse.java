package com.qzh.adx.material.domain.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class CaptureReportResponse {
    private String batchNo;
    private String batchStatus;
    private LocalDateTime finishedAt;
    private Integer totalFetched;
    private Integer newFetched;
    private Integer duplicateFiltered;
    @Builder.Default
    private List<DramaMaterialSummaryDto> items = List.of();

    public static CaptureReportResponse empty() {
        return CaptureReportResponse.builder()
                .batchNo("")
                .batchStatus("")
                .finishedAt(null)
                .totalFetched(0)
                .newFetched(0)
                .duplicateFiltered(0)
                .items(List.of())
                .build();
    }
}
