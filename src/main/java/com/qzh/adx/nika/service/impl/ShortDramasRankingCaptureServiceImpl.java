package com.qzh.adx.nika.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.qzh.adx.config.AdxProperties;
import com.qzh.adx.config.DataSourceNames;
import com.qzh.adx.nika.domain.entity.ShortDramasRankingEntity;
import com.qzh.adx.nika.domain.enums.RankingAdxCrawlStatus;
import com.qzh.adx.nika.mapper.ShortDramasRankingMapper;
import com.qzh.adx.nika.service.ShortDramasRankingCaptureService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ShortDramasRankingCaptureServiceImpl implements ShortDramasRankingCaptureService {

    private final ShortDramasRankingMapper shortDramasRankingMapper;
    private final AdxProperties adxProperties;

    @Override
    @DS(DataSourceNames.NIKA)
    public List<ShortDramasRankingEntity> listPendingForCapture(int limit, Integer rankingCategory) {
        int fetchSize = limit > 0 ? limit : 100;
        int querySize = Math.min(fetchSize * 3, 1000);
        LambdaQueryWrapper<ShortDramasRankingEntity> wrapper = Wrappers.lambdaQuery(ShortDramasRankingEntity.class)
                .and(w -> {
                    w.isNull(ShortDramasRankingEntity::getAdxCrawlStatus)
                            .or()
                            .eq(ShortDramasRankingEntity::getAdxCrawlStatus, RankingAdxCrawlStatus.PENDING.name());
                    if (adxProperties.getRankingCapture().isRetryNoResult()) {
                        w.or().eq(ShortDramasRankingEntity::getAdxCrawlStatus, RankingAdxCrawlStatus.NO_RESULT.name());
                    }
                    if (adxProperties.getRankingCapture().isRetryFailed()) {
                        w.or().eq(ShortDramasRankingEntity::getAdxCrawlStatus, RankingAdxCrawlStatus.FAILED.name());
                    }
                })
                .isNotNull(ShortDramasRankingEntity::getPlayletName)
                .ne(ShortDramasRankingEntity::getPlayletName, "")
                .orderByAsc(ShortDramasRankingEntity::getPlayletRanking)
                .orderByDesc(ShortDramasRankingEntity::getCreateTime)
                .last("limit " + querySize);
        if (rankingCategory != null) {
            wrapper.eq(ShortDramasRankingEntity::getRankingCategory, rankingCategory);
        }
        List<ShortDramasRankingEntity> rows = shortDramasRankingMapper.selectList(wrapper);
        Map<String, ShortDramasRankingEntity> deduped = new LinkedHashMap<>();
        for (ShortDramasRankingEntity row : rows) {
            if (!StringUtils.hasText(row.getPlayletName())) {
                continue;
            }
            String key = row.getPlayletName().trim();
            deduped.putIfAbsent(key, row);
            if (deduped.size() >= fetchSize) {
                break;
            }
        }
        return new ArrayList<>(deduped.values());
    }

    @Override
    @DS(DataSourceNames.NIKA)
    public void markStatusByIds(List<Long> ids, RankingAdxCrawlStatus status) {
        if (CollectionUtils.isEmpty(ids) || status == null) {
            return;
        }
        ShortDramasRankingEntity update = new ShortDramasRankingEntity();
        update.setAdxCrawlStatus(status.name());
        shortDramasRankingMapper.update(update,
                Wrappers.lambdaQuery(ShortDramasRankingEntity.class).in(ShortDramasRankingEntity::getId, ids));
    }
}
