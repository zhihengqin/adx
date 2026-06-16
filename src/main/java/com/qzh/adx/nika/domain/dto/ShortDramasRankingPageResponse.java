package com.qzh.adx.nika.domain.dto;

import com.qzh.adx.nika.domain.entity.ShortDramasRankingEntity;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ShortDramasRankingPageResponse {

    private List<ShortDramasRankingEntity> records;
    private long total;
    private long current;
    private long size;
    private long pages;
}
