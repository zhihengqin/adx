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

import java.util.List;

@Service
@RequiredArgsConstructor
public class ShortDramasRankingCaptureServiceImpl implements ShortDramasRankingCaptureService {

    private final ShortDramasRankingMapper shortDramasRankingMapper;
    private final AdxProperties adxProperties;

    @Override
    @DS(DataSourceNames.NIKA)
    public List<ShortDramasRankingEntity> listPendingForCapture(int limit, Integer rankingCategory) {
        int fetchSize = limit > 0 ? limit : 100;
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
                .last("limit " + fetchSize);
        if (rankingCategory != null) {
            wrapper.eq(ShortDramasRankingEntity::getRankingCategory, rankingCategory);
        }
        return shortDramasRankingMapper.selectList(wrapper);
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
