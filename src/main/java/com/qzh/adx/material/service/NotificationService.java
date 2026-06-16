package com.qzh.adx.material.service;

import com.qzh.adx.material.domain.dto.CaptureReportResponse;

public interface NotificationService {

    void notifyCaptureResult(CaptureReportResponse response);
}
