package com.qzh.adx.material.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AuditResultRequest {

    @NotBlank
    private String materialExternalId;

    @NotBlank
    private String auditStatus;
}
