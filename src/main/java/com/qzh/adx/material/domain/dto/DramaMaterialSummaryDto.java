package com.qzh.adx.material.domain.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DramaMaterialSummaryDto {
    private String dramaName;
    private String dramaType;
    private LocalDateTime onlineTime;
    private String videoLink;
    private String copyrightOwner;
    private Long materialCount;
}
