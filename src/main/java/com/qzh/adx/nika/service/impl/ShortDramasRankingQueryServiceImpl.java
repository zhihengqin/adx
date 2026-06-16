package com.qzh.adx.nika.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.qzh.adx.nika.domain.dto.ShortDramasRankingPageResponse;
import com.qzh.adx.nika.domain.dto.ShortDramasRankingQueryRequest;
import com.qzh.adx.nika.domain.entity.ShortDramasRankingEntity;
import com.qzh.adx.nika.mapper.ShortDramasRankingMapper;
import com.qzh.adx.nika.service.ShortDramasRankingQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.sql.Timestamp;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ShortDramasRankingQueryServiceImpl implements ShortDramasRankingQueryService {

    private final ShortDramasRankingMapper shortDramasRankingMapper;

    @Override
    public ShortDramasRankingPageResponse pageQuery(ShortDramasRankingQueryRequest request) {
        LambdaQueryWrapper<ShortDramasRankingEntity> wrapper = new LambdaQueryWrapper<>();
        if (request.getPlayletId() != null) {
            wrapper.eq(ShortDramasRankingEntity::getPlayletId, request.getPlayletId());
        }
        if (StringUtils.hasText(request.getPlayletName())) {
            wrapper.like(ShortDramasRankingEntity::getPlayletName, request.getPlayletName().trim());
        }
        if (StringUtils.hasText(request.getPlayletSource())) {
            wrapper.eq(ShortDramasRankingEntity::getPlayletSource, request.getPlayletSource().trim());
        }
        if (request.getRankingCategory() != null) {
            wrapper.eq(ShortDramasRankingEntity::getRankingCategory, request.getRankingCategory());
        }
        if (StringUtils.hasText(request.getMessageId())) {
            wrapper.eq(ShortDramasRankingEntity::getMessageId, request.getMessageId().trim());
        }
        if (request.getCreateTimeStart() != null) {
            wrapper.ge(ShortDramasRankingEntity::getCreateTime, toDate(request.getCreateTimeStart()));
        }
        if (request.getCreateTimeEnd() != null) {
            wrapper.le(ShortDramasRankingEntity::getCreateTime, toDate(request.getCreateTimeEnd()));
        }
        wrapper.orderByAsc(ShortDramasRankingEntity::getPlayletRanking)
                .orderByDesc(ShortDramasRankingEntity::getCreateTime);

        long current = request.getCurrent() > 0 ? request.getCurrent() : 1;
        long size = request.getSize() > 0 ? request.getSize() : 20;
        Page<ShortDramasRankingEntity> page = shortDramasRankingMapper.selectPage(
                new Page<>(current, size), wrapper);

        return ShortDramasRankingPageResponse.builder()
                .records(page.getRecords())
                .total(page.getTotal())
                .current(page.getCurrent())
                .size(page.getSize())
                .pages(page.getPages())
                .build();
    }

    private static java.util.Date toDate(LocalDateTime dateTime) {
        return Timestamp.valueOf(dateTime);
    }
}
