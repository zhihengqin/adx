package com.qzh.adx.material.service;

import com.qzh.adx.material.domain.dto.CaptureReportResponse;
import com.qzh.adx.material.domain.dto.RankingCaptureReportResponse;

public interface CaptureOrchestratorService {

    CaptureReportResponse runCaptureTask();

    RankingCaptureReportResponse runRankingCaptureTask();

    CaptureReportResponse getLatestReport();
}
