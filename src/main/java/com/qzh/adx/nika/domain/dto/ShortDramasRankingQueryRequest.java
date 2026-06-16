package com.qzh.adx.nika.domain.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
public class ShortDramasRankingQueryRequest {

    private Long playletId;

    /** 短剧名称，模糊匹配 */
    private String playletName;

    /** 短剧来源，如 fanqie */
    private String playletSource;

    /** 1=时速榜，2=热力榜 */
    private Integer rankingCategory;

    private String messageId;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTimeStart;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTimeEnd;

    private long current = 1;

    private long size = 20;
}
