package com.qzh.adx.material.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qzh.adx.config.DataSourceNames;
import com.qzh.adx.material.domain.dto.DramaMaterialSummaryDto;
import com.qzh.adx.material.domain.entity.DramaEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@DS(DataSourceNames.ADX)
public interface DramaMapper extends BaseMapper<DramaEntity> {

    List<DramaMaterialSummaryDto> summarizeByBatchNo(@Param("batchNo") String batchNo);
}
