package com.qzh.adx.material.service;

import com.qzh.adx.material.domain.dto.ScrapedMaterial;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public interface AdxCrawlerService {

    List<ScrapedMaterial> fetchTodayNewMaterials(LocalDate targetDate, int topN);

    void fetchTodayNewMaterialsByBatch(LocalDate targetDate, int topN, int playletBatchSize,
                                       Consumer<List<ScrapedMaterial>> batchConsumer);

    List<ScrapedMaterial> fetchTopMaterialsByPlayletName(String playletName, LocalDate targetDate, int topN);

    Optional<ScrapedMaterial> fetchTopMaterialByPlayletName(String playletName, LocalDate targetDate);
}
