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
    @Scheduled(cron = "${adx.schedule.daily-cron}")
    public void executeDailyCapture() {
        log.info("Start scheduled daily capture task");
        captureOrchestratorService.runCaptureTask();
        log.info("Scheduled daily capture task finished");
    }

    @Scheduled(cron = "${adx.schedule.ranking-cron}")
    public void executeRankingCapture() {
        log.info("Start scheduled ranking capture task");
        captureOrchestratorService.runRankingCaptureTask();
        log.info("Scheduled ranking capture task finished");
    }
}
