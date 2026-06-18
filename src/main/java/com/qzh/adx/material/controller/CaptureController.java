package com.qzh.adx.material.controller;

import com.qzh.adx.material.domain.dto.CaptureReportResponse;
import com.qzh.adx.material.domain.dto.CaptureTriggerResponse;
import com.qzh.adx.material.domain.dto.RankingCaptureReportResponse;
import com.qzh.adx.material.service.CaptureAsyncRunner;
import com.qzh.adx.material.service.CaptureOrchestratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 捕获控制类，提供捕获相关的RESTful API接口
 * 使用@RestController注解标记这是一个Spring MVC的控制器，所有方法默认返回JSON格式数据
 * @RequestMapping("/api/capture")定义了该控制器的基础URL路径
 */
@RestController
@RequestMapping("/api/capture")
@RequiredArgsConstructor
public class CaptureController {

/**
 * 捕获编排服务控制器类
 * 提供捕获任务相关的REST API接口
 */
    private final CaptureOrchestratorService captureOrchestratorService; // 捕获编排服务，用于执行捕获任务相关操作
    private final CaptureAsyncRunner captureAsyncRunner;

/**
 * 立即运行捕获任务
 * @return 返回异步任务触发信息
 */
    @PostMapping("/run")
    public CaptureTriggerResponse runNow() {
        return captureAsyncRunner.triggerCaptureTaskAsync(); // 异步触发任务，避免HTTP超时
    }

/**
 * 运行排名捕获任务
 * @return 返回排名捕获任务执行后的报告
 */
    @PostMapping("/run-ranking")
    public RankingCaptureReportResponse runRankingCapture() {
        return captureOrchestratorService.runRankingCaptureTask(); // 调用服务层方法执行排名捕获任务并返回报告
    }

/**
 * 获取最新的捕获报告
 * @return 返回最新的捕获任务报告
 */
    @GetMapping("/report/latest")
    public CaptureReportResponse latestReport() {
        return captureOrchestratorService.getLatestReport(); // 调用服务层方法获取最新的捕获报告
    }

/**
 * 根据批次号获取抓取进度/结果
 * @param batchNo 批次号
 * @return 批次抓取报告
 */
    @GetMapping("/report/{batchNo}")
    public CaptureReportResponse reportByBatchNo(@PathVariable String batchNo) {
        return captureOrchestratorService.getReportByBatchNo(batchNo);
    }
}
