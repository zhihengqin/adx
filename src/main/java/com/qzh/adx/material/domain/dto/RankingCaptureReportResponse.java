package com.qzh.adx.material.domain.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class RankingCaptureReportResponse {

    private String batchNo;
    private LocalDateTime finishedAt;
    /** 去重后的剧名数量 */
    private int playletCount;
    /** 成功入库或已存在素材 */
    private int successCount;
    /** ADX 无搜索结果 */
    private int noResultCount;
    /** 抓取异常 */
    private int failedCount;
    private int newFetched;
    private int duplicateFiltered;
    @Builder.Default
    private List<DramaMaterialSummaryDto> items = List.of();
}
