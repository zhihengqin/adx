package com.qzh.adx.material.service;

import com.qzh.adx.material.domain.dto.ScrapedMaterial;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AdxCrawlerService {

    List<ScrapedMaterial> fetchTodayNewMaterials(LocalDate targetDate, int topN);

    Optional<ScrapedMaterial> fetchTopMaterialByPlayletName(String playletName, LocalDate targetDate);
}
