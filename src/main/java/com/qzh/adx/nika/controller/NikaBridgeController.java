package com.qzh.adx.nika.controller;

import com.qzh.adx.nika.domain.dto.NikaHighlightSubmitRequest;
import com.qzh.adx.nika.domain.dto.NikaSocketMessageRequest;
import com.qzh.adx.nika.service.NikaBridgeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/**
 * NikaBridgeController 类是一个REST控制器，处理与Nika桥接相关的API请求
 * 使用了Spring框架的@RestController和@RequestMapping注解进行配置
 * 通过@RequiredArgsConstructor注解实现了依赖注入
 */
@RestController
@RequestMapping("/api/nika/bridge")
@RequiredArgsConstructor
public class NikaBridgeController {

    /**
     * 注入NikaBridgeService服务，用于处理业务逻辑
     */
    private final NikaBridgeService nikaBridgeService;

    /**
     * 处理媒体包提交的POST请求
     * @param request 包含媒体包提交所需数据的请求对象，使用@Valid进行验证
     * @return 返回处理结果的JsonNode对象
     */
    @PostMapping("/mediakit/submit")
    public JsonNode submitMediaKit(@Valid @RequestBody NikaHighlightSubmitRequest request) {
        return nikaBridgeService.submitMediaKit(request);
    }

    /**
     * 处理媒体包轮询的POST请求
     * @return 返回轮询结果的JsonNode对象
     */
    @PostMapping("/mediakit/poll")
    public JsonNode pollMediaKit() {
        return nikaBridgeService.pollMediaKit();
    }

    /**
     * 处理Socket消息发送的POST请求
     * @param request 包含Socket消息内容的请求对象，使用@Valid进行验证
     * @return 返回消息发送结果的JsonNode对象
     */
    @PostMapping("/socket/send")
    public JsonNode sendSocketMessage(@Valid @RequestBody NikaSocketMessageRequest request) {
        return nikaBridgeService.sendSocketMessage(request);
    }
}
