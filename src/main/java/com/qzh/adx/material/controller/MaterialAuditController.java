package com.qzh.adx.material.controller;

import com.qzh.adx.material.domain.dto.AuditResultRequest;
import com.qzh.adx.material.service.MaterialLifecycleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 物料审核控制器
 * 提供物料审核相关的HTTP接口
 */
@RestController
@RequestMapping("/api/material")
@RequiredArgsConstructor
public class MaterialAuditController {

    /**
     * 物料生命周期服务
     * 用于处理物料审核相关的业务逻辑
     */
    private final MaterialLifecycleService materialLifecycleService;

    /**
     * 同步审核结果接口
     *
     * @param request 审核结果请求参数，包含物料外部ID和审核状态
     * @throws InvalidDataException 当请求参数不合法时抛出
     */
    @PostMapping("/audit-result")
    public void syncAuditResult(@RequestBody @Valid AuditResultRequest request) {
        // 调用物料生命周期服务处理审核结果
        materialLifecycleService.handleAuditResult(request.getMaterialExternalId(), request.getAuditStatus());
    }
}
