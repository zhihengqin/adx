package com.qzh.adx.nika.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qzh.adx.config.DataSourceNames;
import com.qzh.adx.nika.domain.entity.ShortDramasRankingEntity;

@DS(DataSourceNames.NIKA)
public interface ShortDramasRankingMapper extends BaseMapper<ShortDramasRankingEntity> {
}
