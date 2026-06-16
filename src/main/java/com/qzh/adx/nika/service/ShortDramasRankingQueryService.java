package com.qzh.adx.nika.service;

import com.qzh.adx.nika.domain.dto.ShortDramasRankingPageResponse;
import com.qzh.adx.nika.domain.dto.ShortDramasRankingQueryRequest;

public interface ShortDramasRankingQueryService {

    ShortDramasRankingPageResponse pageQuery(ShortDramasRankingQueryRequest request);
}
