package com.qzh.adx.material.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qzh.adx.config.AdxProperties;
import com.qzh.adx.material.client.AdxRayHumanDelay;
import com.qzh.adx.material.domain.dto.CaptureReportResponse;
import com.qzh.adx.material.domain.dto.DramaMaterialSummaryDto;
import com.qzh.adx.material.domain.dto.RankingCaptureReportResponse;
import com.qzh.adx.material.domain.dto.ScrapedMaterial;
import com.qzh.adx.material.domain.entity.CaptureBatchEntity;
import com.qzh.adx.material.domain.entity.DramaEntity;
import com.qzh.adx.material.domain.entity.MaterialEntity;
import com.qzh.adx.material.domain.enums.AuditStatus;
import com.qzh.adx.material.domain.enums.BatchStatus;
import com.qzh.adx.material.domain.enums.MaterialSourceType;
import com.qzh.adx.material.mapper.CaptureBatchMapper;
import com.qzh.adx.material.mapper.DramaMapper;
import com.qzh.adx.material.mapper.MaterialMapper;
import com.qzh.adx.material.service.AdxCrawlerService;
import com.qzh.adx.material.service.CaptureOrchestratorService;
import com.qzh.adx.material.service.NotificationService;
import com.qzh.adx.material.service.UploadService;
import com.qzh.adx.nika.domain.entity.ShortDramasRankingEntity;
import com.qzh.adx.nika.domain.enums.RankingAdxCrawlStatus;
import com.qzh.adx.nika.service.ShortDramasRankingCaptureService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CaptureOrchestratorServiceImpl implements CaptureOrchestratorService {

    private static final DateTimeFormatter BATCH_NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final AdxProperties adxProperties;
    private final AdxCrawlerService adxCrawlerService;
    private final DramaMapper dramaMapper;
    private final MaterialMapper materialMapper;
    private final CaptureBatchMapper captureBatchMapper;
    private final UploadService uploadService;
    private final NotificationService notificationService;
    private final ShortDramasRankingCaptureService shortDramasRankingCaptureService;
    private final AdxRayHumanDelay humanDelay;

    /** 定时任务：adx_material 存当日新增 Top200，不写 adx_drama */
    @Override
    public CaptureReportResponse runCaptureTask() {
        String batchNo = LocalDateTime.now().format(BATCH_NO_FORMATTER);
        return runCaptureTask(batchNo);
    }

    @Override
    public CaptureReportResponse runCaptureTask(String batchNo) {
        CaptureBatchEntity batch = createRunningBatch(batchNo);
        AtomicInteger totalFetched = new AtomicInteger(0);
        AtomicInteger newFetched = new AtomicInteger(0);
        AtomicInteger duplicateFiltered = new AtomicInteger(0);

        try {
            if (!isHttpTriggered()) {
                humanDelay.pauseScheduleJitter();
            }
            adxCrawlerService.fetchTodayNewMaterialsByBatch(
                    LocalDate.now(),
                    adxProperties.getLimits().getDailyTopN(),
                    adxProperties.getLimits().getPlayletBatchSize(),
                    batchMaterials -> {
                        SaveResult saveResult = saveMaterials(batchMaterials, batchNo);
                        totalFetched.addAndGet(saveResult.newCount());
                        newFetched.addAndGet(saveResult.newCount());
                        duplicateFiltered.addAndGet(saveResult.duplicateCount());
                    });

            int uploadedCount = uploadService.uploadByBatchNo(batchNo);
            CaptureReportResponse report = buildReport(batchNo, totalFetched.get(), newFetched.get(), duplicateFiltered.get());
            notificationService.notifyCaptureResult(report);
            finishBatch(batch, BatchStatus.SUCCESS, totalFetched.get(), newFetched.get(), duplicateFiltered.get(),
                    "dailyMaterial uploaded=" + uploadedCount);
            return report;
        } catch (Exception ex) {
            finishBatch(batch, BatchStatus.FAILED, totalFetched.get(), newFetched.get(), duplicateFiltered.get(),
                    ex.getMessage());
            throw ex;
        }
    }

    /** NiKa 剧名搜索：adx_drama 存最高曝光素材，不写 adx_material */
    @Override
    public RankingCaptureReportResponse runRankingCaptureTask() {
        String batchNo = LocalDateTime.now().format(BATCH_NO_FORMATTER);
        CaptureBatchEntity batch = createRunningBatch(batchNo);
        LocalDate targetDate = LocalDate.now();

        int playletCount = 0;
        int successCount = 0;
        int noResultCount = 0;
        int failedCount = 0;
        int newFetched = 0;
        int duplicateFiltered = 0;

        try {
            if (!isHttpTriggered()) {
                humanDelay.pauseRankingCaptureJitter();
            }
            List<ShortDramasRankingEntity> pending = shortDramasRankingCaptureService.listPendingForCapture(
                    adxProperties.getRankingCapture().getBatchSize(),
                    adxProperties.getRankingCapture().getRankingCategory());
            Map<String, List<ShortDramasRankingEntity>> grouped = groupPendingByPlayletName(pending);
            playletCount = grouped.size();
            log.info("Ranking capture start, batchNo={}, pendingRecords={}, uniquePlayletNames={}",
                    batchNo, pending.size(), playletCount);

            List<Map.Entry<String, List<ShortDramasRankingEntity>>> groupedEntries = new ArrayList<>(grouped.entrySet());
            Collections.shuffle(groupedEntries);

            for (Map.Entry<String, List<ShortDramasRankingEntity>> entry : groupedEntries) {
                String playletName = entry.getKey();
                List<ShortDramasRankingEntity> rankingRecords = entry.getValue();
                List<Long> rankingIds = rankingRecords.stream()
                        .map(ShortDramasRankingEntity::getId)
                        .collect(Collectors.toList());
                ShortDramasRankingEntity rankingRef = rankingRecords.getFirst();
                try {
                    List<ScrapedMaterial> topMaterials = adxCrawlerService.fetchTopMaterialsByPlayletName(
                            playletName, targetDate, adxProperties.getRankingCapture().getSearchPageSize());
                    if (topMaterials.isEmpty()) {
                        shortDramasRankingCaptureService.markStatusByIds(rankingIds, RankingAdxCrawlStatus.NO_RESULT);
                        noResultCount++;
                        continue;
                    }
                    Set<String> existingMaterialIds = loadExistingDramaMaterialIds(playletName);
                    List<ScrapedMaterial> newMaterials = new ArrayList<>();
                    int duplicatedCount = 0;
                    for (ScrapedMaterial material : topMaterials) {
                        if (!StringUtils.hasText(material.getMaterialExternalId())) {
                            continue;
                        }
                        String materialId = material.getMaterialExternalId().trim();
                        if (existingMaterialIds.contains(materialId)) {
                            duplicatedCount++;
                            continue;
                        }
                        existingMaterialIds.add(materialId);
                        newMaterials.add(material);
                    }

                    int savedCount = 0;
                    for (ScrapedMaterial material : newMaterials) {
                        SaveResult saveResult = saveRankingDrama(rankingRef, material, batchNo);
                        savedCount += saveResult.newCount();
                    }
                    log.info("Ranking capture playletName={}, fetched={}, saved={}, duplicated={}",
                            playletName, newMaterials.size(), savedCount, duplicatedCount);
                    if (savedCount == 0 && duplicatedCount == 0) {
                        shortDramasRankingCaptureService.markStatusByIds(rankingIds, RankingAdxCrawlStatus.FAILED);
                        failedCount++;
                        continue;
                    }
                    newFetched += savedCount;
                    duplicateFiltered += duplicatedCount;
                    shortDramasRankingCaptureService.markStatusByIds(rankingIds, RankingAdxCrawlStatus.SUCCESS);
                    successCount++;
                } catch (Exception ex) {
                    log.warn("Ranking capture failed for playletName={}, reason={}", playletName, ex.getMessage());
                    shortDramasRankingCaptureService.markStatusByIds(rankingIds, RankingAdxCrawlStatus.FAILED);
                    failedCount++;
                }
            }

            RankingCaptureReportResponse report = buildRankingReport(
                    batchNo, playletCount, successCount, noResultCount, failedCount, newFetched, duplicateFiltered);
            finishBatch(batch, BatchStatus.SUCCESS, newFetched + duplicateFiltered, newFetched, duplicateFiltered,
                    "rankingDrama only");
            log.info("Ranking capture finished, batchNo={}, report={}", batchNo, report);
            return report;
        } catch (Exception ex) {
            finishBatch(batch, BatchStatus.FAILED, newFetched + duplicateFiltered, newFetched, duplicateFiltered,
                    ex.getMessage());
            throw ex;
        }
    }

    private Map<String, List<ShortDramasRankingEntity>> groupPendingByPlayletName(
            List<ShortDramasRankingEntity> pending) {
        Map<String, List<ShortDramasRankingEntity>> grouped = new LinkedHashMap<>();
        for (ShortDramasRankingEntity ranking : pending) {
            if (!StringUtils.hasText(ranking.getPlayletName())) {
                continue;
            }
            String playletName = ranking.getPlayletName().trim();
            grouped.computeIfAbsent(playletName, key -> new ArrayList<>()).add(ranking);
        }
        return grouped;
    }

    @Override
    public CaptureReportResponse getLatestReport() {
        CaptureBatchEntity latest = captureBatchMapper.selectOne(new LambdaQueryWrapper<CaptureBatchEntity>()
                .eq(CaptureBatchEntity::getBatchStatus, BatchStatus.SUCCESS.name())
                .like(CaptureBatchEntity::getRemark, "dailyMaterial")
                .orderByDesc(CaptureBatchEntity::getStartedAt)
                .last("limit 1"));
        if (latest == null) {
            latest = captureBatchMapper.selectOne(new LambdaQueryWrapper<CaptureBatchEntity>()
                    .eq(CaptureBatchEntity::getBatchStatus, BatchStatus.SUCCESS.name())
                    .orderByDesc(CaptureBatchEntity::getStartedAt)
                    .last("limit 1"));
        }
        if (latest == null) {
            return CaptureReportResponse.empty();
        }
        return buildReport(latest.getBatchNo(), latest.getTotalFetched(), latest.getNewFetched(),
                latest.getDuplicateFiltered());
    }

    @Override
    public CaptureReportResponse getReportByBatchNo(String batchNo) {
        if (!StringUtils.hasText(batchNo)) {
            return CaptureReportResponse.empty();
        }
        CaptureBatchEntity batch = captureBatchMapper.selectOne(new LambdaQueryWrapper<CaptureBatchEntity>()
                .eq(CaptureBatchEntity::getBatchNo, batchNo.trim())
                .last("limit 1"));
        if (batch == null) {
            return CaptureReportResponse.empty();
        }
        return buildReport(batch.getBatchNo(), batch.getTotalFetched(), batch.getNewFetched(),
                batch.getDuplicateFiltered());
    }

    private CaptureBatchEntity createRunningBatch(String batchNo) {
        CaptureBatchEntity entity = new CaptureBatchEntity();
        entity.setBatchNo(batchNo);
        entity.setBatchStatus(BatchStatus.RUNNING.name());
        entity.setStartedAt(LocalDateTime.now());
        entity.setTotalFetched(0);
        entity.setNewFetched(0);
        entity.setDuplicateFiltered(0);
        captureBatchMapper.insert(entity);
        return entity;
    }

    private void finishBatch(CaptureBatchEntity batch, BatchStatus status, int totalFetched, int newFetched,
                             int duplicateFiltered, String remark) {
        batch.setBatchStatus(status.name());
        batch.setFinishedAt(LocalDateTime.now());
        batch.setTotalFetched(totalFetched);
        batch.setNewFetched(newFetched);
        batch.setDuplicateFiltered(duplicateFiltered);
        batch.setRemark(remark);
        captureBatchMapper.updateById(batch);
    }

    private SaveResult saveMaterials(List<ScrapedMaterial> materials, String batchNo) {
        FilterResult filtered = filterDailyMaterialsBeforeInsert(materials);
        int newCount = 0;
        int duplicateCount = filtered.duplicateCount();
        for (ScrapedMaterial scraped : filtered.materials()) {
            SaveResult result = saveDailyMaterial(scraped, batchNo);
            newCount += result.newCount();
            duplicateCount += result.duplicateCount();
        }
        return new SaveResult(newCount, duplicateCount);
    }

    private SaveResult saveDailyMaterial(ScrapedMaterial scraped, String batchNo) {
        if (!StringUtils.hasText(scraped.getDramaName()) || !StringUtils.hasText(scraped.getMaterialExternalId())) {
            return new SaveResult(0, 0);
        }

        MaterialEntity entity = new MaterialEntity();
        entity.setMaterialExternalId(scraped.getMaterialExternalId().trim());
        entity.setDramaId(null);
        entity.setDramaName(scraped.getDramaName().trim());
        entity.setDramaType(scraped.getDramaType());
        entity.setOnlineTime(scraped.getOnlineTime());
        entity.setVideoLink(scraped.getVideoLink());
        entity.setVideoWidth(scraped.getVideoWidth());
        entity.setVideoHeight(scraped.getVideoHeight());
        entity.setCopyrightOwner(scraped.getCopyrightOwner());
        entity.setSourceType(MaterialSourceType.DAILY_NEW_TOP.name());
        entity.setBatchNo(batchNo);
        entity.setExposure(Objects.requireNonNullElse(scraped.getExposure(), 0L));
        entity.setAuditStatus(AuditStatus.PENDING.name());
        materialMapper.insert(entity);
        return new SaveResult(1, 0);
    }

    /** NiKa 剧名 + ADX 最高曝光 → adx_drama */
    private SaveResult saveRankingDrama(ShortDramasRankingEntity ranking, ScrapedMaterial scraped, String batchNo) {
        if (ranking == null || !StringUtils.hasText(ranking.getPlayletName())) {
            return new SaveResult(0, 0);
        }
        if (!StringUtils.hasText(scraped.getMaterialExternalId())) {
            return new SaveResult(0, 0);
        }

        String playletName = ranking.getPlayletName().trim();
        String dramaExternalId = resolveDramaExternalId(ranking);
        DramaEntity drama = new DramaEntity();
        drama.setDramaExternalId(dramaExternalId);
        drama.setDramaName(playletName);
        drama.setDramaType(resolveDramaType(ranking));
        drama.setRankingCategory(ranking.getRankingCategory());
        drama.setPlayletRanking(ranking.getPlayletRanking());
        drama.setMaterialExternalId(scraped.getMaterialExternalId().trim());
        drama.setExposure(Objects.requireNonNullElse(scraped.getExposure(), 0L));
        drama.setOnlineTime(scraped.getOnlineTime());
        drama.setVideoLink(scraped.getVideoLink());
        drama.setVideoWidth(scraped.getVideoWidth());
        drama.setVideoHeight(scraped.getVideoHeight());
        drama.setCopyrightOwner(scraped.getCopyrightOwner());
        drama.setBatchNo(batchNo);

        dramaMapper.insert(drama);
        return new SaveResult(1, 0);
    }

    private FilterResult filterDailyMaterialsBeforeInsert(List<ScrapedMaterial> materials) {
        if (materials == null || materials.isEmpty()) {
            return new FilterResult(List.of(), 0);
        }
        Map<String, Set<String>> existingByDramaName = new HashMap<>();
        List<ScrapedMaterial> filtered = new ArrayList<>();
        int duplicateCount = 0;

        for (ScrapedMaterial scraped : materials) {
            if (!StringUtils.hasText(scraped.getDramaName()) || !StringUtils.hasText(scraped.getMaterialExternalId())) {
                continue;
            }
            String dramaName = scraped.getDramaName().trim();
            String materialId = scraped.getMaterialExternalId().trim();
            Set<String> existingMaterialIds = existingByDramaName.computeIfAbsent(
                    dramaName, this::loadExistingDailyMaterialIds);
            if (existingMaterialIds.contains(materialId)) {
                duplicateCount++;
                continue;
            }
            existingMaterialIds.add(materialId);
            filtered.add(scraped);
        }

        return new FilterResult(filtered, duplicateCount);
    }

    private Set<String> loadExistingDailyMaterialIds(String dramaName) {
        List<MaterialEntity> existingRows = materialMapper.selectList(new LambdaQueryWrapper<MaterialEntity>()
                .eq(MaterialEntity::getDramaName, dramaName)
                .isNotNull(MaterialEntity::getMaterialExternalId));
        Set<String> ids = new HashSet<>();
        for (MaterialEntity row : existingRows) {
            if (StringUtils.hasText(row.getMaterialExternalId())) {
                ids.add(row.getMaterialExternalId().trim());
            }
        }
        return ids;
    }

    private Set<String> loadExistingDramaMaterialIds(String playletName) {
        List<DramaEntity> existingRows = dramaMapper.selectList(new LambdaQueryWrapper<DramaEntity>()
                .eq(DramaEntity::getDramaName, playletName)
                .isNotNull(DramaEntity::getMaterialExternalId));
        Set<String> ids = new HashSet<>();
        for (DramaEntity row : existingRows) {
            if (StringUtils.hasText(row.getMaterialExternalId())) {
                ids.add(row.getMaterialExternalId().trim());
            }
        }
        return ids;
    }

    private RankingCaptureReportResponse buildRankingReport(String batchNo, int playletCount, int successCount,
                                                            int noResultCount, int failedCount,
                                                            int newFetched, int duplicateFiltered) {
        List<DramaMaterialSummaryDto> items = dramaMapper.summarizeByBatchNo(batchNo);
        CaptureBatchEntity batch = captureBatchMapper.selectOne(new LambdaQueryWrapper<CaptureBatchEntity>()
                .eq(CaptureBatchEntity::getBatchNo, batchNo)
                .last("limit 1"));
        return RankingCaptureReportResponse.builder()
                .batchNo(batchNo)
                .finishedAt(batch == null ? null : batch.getFinishedAt())
                .playletCount(playletCount)
                .successCount(successCount)
                .noResultCount(noResultCount)
                .failedCount(failedCount)
                .newFetched(newFetched)
                .duplicateFiltered(duplicateFiltered)
                .items(items)
                .build();
    }

    private String resolveDramaExternalId(ShortDramasRankingEntity ranking) {
        if (ranking.getPlayletId() != null) {
            return String.valueOf(ranking.getPlayletId());
        }
        return "NAME:" + ranking.getPlayletName().trim();
    }

    private String resolveDramaType(ShortDramasRankingEntity ranking) {
        if (StringUtils.hasText(ranking.getPlayletSource())) {
            return ranking.getPlayletSource().trim();
        }
        if (ranking.getRankingCategory() != null) {
            return String.valueOf(ranking.getRankingCategory());
        }
        return "";
    }

    private boolean isHttpTriggered() {
        return RequestContextHolder.getRequestAttributes() != null;
    }

    private CaptureReportResponse buildReport(String batchNo, int totalFetched, int newFetched, int duplicateFiltered) {
        CaptureBatchEntity batch = captureBatchMapper.selectOne(new LambdaQueryWrapper<CaptureBatchEntity>()
                .eq(CaptureBatchEntity::getBatchNo, batchNo)
                .last("limit 1"));
        List<DramaMaterialSummaryDto> items = materialMapper.summarizeByBatchNo(batchNo);
        return CaptureReportResponse.builder()
                .batchNo(batchNo)
                .batchStatus(batch == null ? "" : batch.getBatchStatus())
                .finishedAt(batch == null ? null : batch.getFinishedAt())
                .totalFetched(totalFetched)
                .newFetched(newFetched)
                .duplicateFiltered(duplicateFiltered)
                .items(items)
                .build();
    }

    private record SaveResult(int newCount, int duplicateCount) {
    }

    private record FilterResult(List<ScrapedMaterial> materials, int duplicateCount) {
    }
}
