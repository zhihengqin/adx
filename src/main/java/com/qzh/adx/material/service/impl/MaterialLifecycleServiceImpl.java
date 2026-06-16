package com.qzh.adx.material.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qzh.adx.material.domain.entity.MaterialEntity;
import com.qzh.adx.material.domain.enums.AuditStatus;
import com.qzh.adx.material.mapper.MaterialMapper;
import com.qzh.adx.material.service.MaterialLifecycleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class MaterialLifecycleServiceImpl implements MaterialLifecycleService {

    private final MaterialMapper materialMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleAuditResult(String materialExternalId, String auditStatus) {
        MaterialEntity material = materialMapper.selectOne(new LambdaQueryWrapper<MaterialEntity>()
                .eq(MaterialEntity::getMaterialExternalId, materialExternalId)
                .eq(MaterialEntity::getDeleted, 0)
                .last("limit 1"));
        if (material == null) {
            throw new IllegalArgumentException("Material not found: " + materialExternalId);
        }
        AuditStatus status = AuditStatus.valueOf(auditStatus);
        material.setAuditStatus(status.name());
        if (status == AuditStatus.REJECTED || status == AuditStatus.WATERMARK_GOVERNANCE) {
            material.setCleanedAt(LocalDateTime.now());
            material.setDeleted(1);
            material.setAuditStatus(AuditStatus.CLEANED.name());
        }
        materialMapper.updateById(material);
    }
}
