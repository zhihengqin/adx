package com.qzh.adx.material.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qzh.adx.config.DataSourceNames;
import com.qzh.adx.material.domain.entity.CaptureBatchEntity;

@DS(DataSourceNames.ADX)
public interface CaptureBatchMapper extends BaseMapper<CaptureBatchEntity> {
}
