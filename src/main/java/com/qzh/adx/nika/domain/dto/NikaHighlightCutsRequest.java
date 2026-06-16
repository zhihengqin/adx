package com.qzh.adx.nika.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class NikaHighlightCutsRequest {

    @NotNull(message = "minDuration不能为空")
    private Integer minDuration;

    @NotNull(message = "maxDuration不能为空")
    private Integer maxDuration;

    @NotNull(message = "maxNumber不能为空")
    private Integer maxNumber;
}
