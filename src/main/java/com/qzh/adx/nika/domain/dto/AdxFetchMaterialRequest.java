package com.qzh.adx.nika.domain.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class AdxFetchMaterialRequest {

    private String dramaName;
    private List<String> adxIds;
    private List<String> videoLinks;

    public boolean hasScopeFilter() {
        if (dramaName != null && !dramaName.isBlank()) {
            return true;
        }
        if (adxIds != null && !adxIds.isEmpty()) {
            return true;
        }
        return videoLinks != null && !videoLinks.isEmpty();
    }
}
