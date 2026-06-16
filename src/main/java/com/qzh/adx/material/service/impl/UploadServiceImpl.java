package com.qzh.adx.material.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qzh.adx.config.AdxProperties;
import com.qzh.adx.material.domain.entity.MaterialEntity;
import com.qzh.adx.material.mapper.MaterialMapper;
import com.qzh.adx.material.service.UploadService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UploadServiceImpl implements UploadService {

    private final MaterialMapper materialMapper;
    private final AdxProperties adxProperties;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int uploadByBatchNo(String batchNo) {
        List<MaterialEntity> materials = materialMapper.selectList(new LambdaQueryWrapper<MaterialEntity>()
                .eq(MaterialEntity::getBatchNo, batchNo)
                .eq(MaterialEntity::getDeleted, 0));
        for (MaterialEntity material : materials) {
            material.setReviewAccount(adxProperties.getUpload().getReviewAccount());
            material.setUploadedAt(LocalDateTime.now());
            materialMapper.updateById(material);
        }
        log.info("Uploaded materials to review account, batchNo={}, count={}", batchNo, materials.size());
        return materials.size();
    }
}
