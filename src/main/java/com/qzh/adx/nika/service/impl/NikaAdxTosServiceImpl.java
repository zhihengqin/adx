package com.qzh.adx.nika.service.impl;

import com.qzh.adx.config.AdxProperties;
import com.qzh.adx.nika.client.NikaGatewayClient;
import com.qzh.adx.nika.domain.dto.AdxFetchMaterialRequest;
import com.qzh.adx.nika.service.NikaAdxTosService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * NikaAdxTosServiceImpl 实现类
 * 实现了 NikaAdxTosService 接口，提供获取物料视频URL的服务
 */
@Service
@RequiredArgsConstructor
public class NikaAdxTosServiceImpl implements NikaAdxTosService {

    // 注入 AdxProperties 配置属性
    private final AdxProperties adxProperties;
    // 注入 NikaGatewayClient 网关客户端
    private final NikaGatewayClient nikaGatewayClient;

    /**
     * 获取物料视频URL
     * @return 返回包含视频URL信息的Map对象
     */
    @Override
    public Map<String, Object> fetchMaterialVideoUrl() {
        // 检查nika网关调用是否启用
        if (!adxProperties.getNika().isEnabled()) {
            // 如果未启用，返回包含跳过标志和消息的Map
            return Map.of("skipped", true, "message", "nika gateway call disabled");
        }
        // 调用网关客户端获取物料视频URL
        return nikaGatewayClient.fetchMaterialVideoUrl(null);
    }

    /**
     * 根据请求获取物料视频URL
     * @param request 包含获取物料视频URL所需的参数
     * @return 返回包含视频URL信息的Map对象
     */
    @Override
    public Map<String, Object> fetchMaterialVideoUrl(AdxFetchMaterialRequest request) {
        // 检查nika网关调用是否启用
        if (!adxProperties.getNika().isEnabled()) {
            // 如果未启用，返回包含跳过标志和消息的Map
            return Map.of("skipped", true, "message", "nika gateway call disabled");
        }
        // 调用网关客户端获取物料视频URL
        return nikaGatewayClient.fetchMaterialVideoUrl(request);
    }
}
