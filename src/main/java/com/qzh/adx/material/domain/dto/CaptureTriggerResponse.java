package com.qzh.adx.material.domain.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class CaptureTriggerResponse {
    private String batchNo;
    private String batchStatus;
    private LocalDateTime startedAt;
    private String message;
}
