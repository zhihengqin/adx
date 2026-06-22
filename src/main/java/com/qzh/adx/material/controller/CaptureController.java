package com.qzh.adx.material.controller;

import com.qzh.adx.material.domain.dto.CaptureReportResponse;
import com.qzh.adx.material.domain.dto.CaptureTriggerResponse;
import com.qzh.adx.material.domain.dto.RankingCaptureReportResponse;
import com.qzh.adx.material.service.CaptureAsyncRunner;
import com.qzh.adx.material.service.CaptureOrchestratorService;
import com.qzh.adx.nika.domain.dto.AdxFetchMaterialRequest;
import com.qzh.adx.nika.service.NikaAdxTosService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/capture")
@RequiredArgsConstructor
public class CaptureController {

    private final CaptureOrchestratorService captureOrchestratorService;
    private final CaptureAsyncRunner captureAsyncRunner;
    private final NikaAdxTosService nikaAdxTosService;

    @PostMapping("/run")
    public CaptureTriggerResponse runNow() {
        return captureAsyncRunner.triggerCaptureTaskAsync();
    }

    @PostMapping("/run-ranking")
    public RankingCaptureReportResponse runRankingCapture() {
        return captureOrchestratorService.runRankingCaptureTask();
    }

    @PostMapping("/fetch-material")
    public Map<String, Object> fetchMaterialVideoUrl(@RequestBody(required = false) AdxFetchMaterialRequest request) {
        if (request == null || !request.hasScopeFilter()) {
            return nikaAdxTosService.fetchMaterialVideoUrl();
        }
        return nikaAdxTosService.fetchMaterialVideoUrl(request);
    }

    @GetMapping("/report/latest")
    public CaptureReportResponse latestReport() {
        return captureOrchestratorService.getLatestReport();
    }

    @GetMapping("/report/{batchNo}")
    public CaptureReportResponse reportByBatchNo(@PathVariable String batchNo) {
        return captureOrchestratorService.getReportByBatchNo(batchNo);
    }
}
