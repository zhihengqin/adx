package com.qzh.adx.material.service.impl;

import com.qzh.adx.material.domain.dto.CaptureTriggerResponse;
import com.qzh.adx.material.domain.enums.BatchStatus;
import com.qzh.adx.material.service.CaptureAsyncRunner;
import com.qzh.adx.material.service.CaptureOrchestratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.Executor;

@Slf4j
@Service
@RequiredArgsConstructor
public class CaptureAsyncRunnerImpl implements CaptureAsyncRunner {

    private static final DateTimeFormatter BATCH_NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private final CaptureOrchestratorService captureOrchestratorService;
    @Qualifier("captureTaskExecutor")
    private final Executor captureTaskExecutor;

    @Override
    public void runCaptureTaskInBackground(String batchNo) {
        try {
            captureOrchestratorService.runCaptureTask(batchNo);
        } catch (Exception ex) {
            log.error("Async capture task failed, batchNo={}, reason={}", batchNo, ex.getMessage(), ex);
        }
    }

    @Override
    public CaptureTriggerResponse triggerCaptureTaskAsync() {
        String batchNo = LocalDateTime.now().format(BATCH_NO_FORMATTER);
        captureTaskExecutor.execute(() -> runCaptureTaskInBackground(batchNo));
        return CaptureTriggerResponse.builder()
                .batchNo(batchNo)
                .batchStatus(BatchStatus.RUNNING.name())
                .startedAt(LocalDateTime.now())
                .message("Capture task started asynchronously")
                .build();
    }
}
