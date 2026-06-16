package com.qzh.adx.material.scheduler;

import com.qzh.adx.material.service.CaptureOrchestratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CaptureScheduler {

    private final CaptureOrchestratorService captureOrchestratorService;
    @Scheduled(cron = "${adx.schedule.cron}")
    public void executeHourlyCapture() {
        log.info("Start scheduled capture task");
        captureOrchestratorService.runCaptureTask();
        captureOrchestratorService.runRankingCaptureTask();
        log.info("Scheduled capture task finished");
    }
}
