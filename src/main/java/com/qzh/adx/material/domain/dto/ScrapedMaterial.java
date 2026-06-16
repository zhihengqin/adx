package com.qzh.adx.material.domain.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ScrapedMaterial {
    private String materialExternalId;
    private String dramaExternalId;
    private String dramaName;
    private String dramaType;
    private LocalDateTime onlineTime;
    private String videoLink;
    private Integer videoWidth;
    private Integer videoHeight;
    private String copyrightOwner;
    private Long exposure;
}
