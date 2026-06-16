package com.qzh.adx.nika.service;

import com.qzh.adx.nika.domain.entity.ShortDramasRankingEntity;
import com.qzh.adx.nika.domain.enums.RankingAdxCrawlStatus;

import java.util.List;

public interface ShortDramasRankingCaptureService {

    List<ShortDramasRankingEntity> listPendingForCapture(int limit, Integer rankingCategory);

    void markStatusByIds(List<Long> ids, RankingAdxCrawlStatus status);
}
