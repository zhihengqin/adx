package com.qzh.adx.material.service;

import com.qzh.adx.material.domain.dto.CaptureTriggerResponse;

public interface CaptureAsyncRunner {

    void runCaptureTaskInBackground(String batchNo);

    CaptureTriggerResponse triggerCaptureTaskAsync();
}
