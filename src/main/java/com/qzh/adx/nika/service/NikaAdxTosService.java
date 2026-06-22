package com.qzh.adx.nika.service;

import com.qzh.adx.nika.domain.dto.AdxFetchMaterialRequest;

import java.util.Map;

public interface NikaAdxTosService {

    Map<String, Object> fetchMaterialVideoUrl();

    Map<String, Object> fetchMaterialVideoUrl(AdxFetchMaterialRequest request);
}
