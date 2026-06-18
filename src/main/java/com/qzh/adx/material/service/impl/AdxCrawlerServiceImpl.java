package com.qzh.adx.material.service.impl;

import tools.jackson.databind.JsonNode;
import com.qzh.adx.config.AdxProperties;
import com.qzh.adx.material.client.AdxRayApiClient;
import com.qzh.adx.material.client.AdxRayAuthService;
import com.qzh.adx.material.client.AdxRayMaterialParser;
import com.qzh.adx.material.client.AdxRayRequestPacing;
import com.qzh.adx.material.domain.dto.ScrapedMaterial;
import com.qzh.adx.material.service.AdxCrawlerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdxCrawlerServiceImpl implements AdxCrawlerService {

    private final AdxProperties adxProperties;
    private final AdxRayApiClient adxRayApiClient;
    private final AdxRayAuthService adxRayAuthService;
    private final AdxRayMaterialParser adxRayMaterialParser;

    @Override
    public List<ScrapedMaterial> fetchTodayNewMaterials(LocalDate targetDate, int topN) {
        List<ScrapedMaterial> allMaterials = new ArrayList<>();
        fetchTodayNewMaterialsByBatch(
                targetDate,
                topN,
                adxProperties.getLimits().getPlayletBatchSize(),
                allMaterials::addAll);
        return allMaterials;
    }

    @Override
    public void fetchTodayNewMaterialsByBatch(LocalDate targetDate, int topN, int playletBatchSize,
                                              Consumer<List<ScrapedMaterial>> batchConsumer) {
        ensureConfigured();
        adxRayAuthService.ensureSession();
        List<Long> playletIds = fetchHotRankingPlayletIds(targetDate);
        if (playletIds.isEmpty()) {
            log.warn("No playlet IDs found from listHotRanking, targetDate={}", targetDate);
            return;
        }
        Collections.shuffle(playletIds);

        Map<String, String> materialTemplate =
                buildParams(adxProperties.getCrawler().getMaterialSearchParams(), targetDate);
        int batchSize = Math.max(1, playletBatchSize);
        int parallelism = Math.max(1, adxProperties.getLimits().getPlayletParallelism());
        ExecutorService executor = Executors.newFixedThreadPool(parallelism);
        try {
            for (int from = 0; from < playletIds.size(); from += batchSize) {
                int to = Math.min(from + batchSize, playletIds.size());
                List<Long> batchPlayletIds = playletIds.subList(from, to);
                log.info("Fetch playlets in batch, from={}, to={}, total={}", from + 1, to, playletIds.size());
                List<CompletableFuture<List<ScrapedMaterial>>> futures = batchPlayletIds.stream()
                        .map(playletId -> CompletableFuture.supplyAsync(() -> fetchMaterialsByPlayletId(materialTemplate, playletId, topN), executor))
                        .toList();
                List<ScrapedMaterial> batchMaterials = new ArrayList<>();
                for (CompletableFuture<List<ScrapedMaterial>> future : futures) {
                    try {
                        batchMaterials.addAll(future.join());
                    } catch (Exception ex) {
                        log.warn("Fetch playlet materials failed in batch, reason={}", ex.getMessage());
                    }
                }
                if (!batchMaterials.isEmpty()) {
                    batchConsumer.accept(batchMaterials);
                }
            }
        } finally {
            executor.shutdown();
        }
    }

    @Override
    public List<ScrapedMaterial> fetchTopMaterialsByPlayletName(String playletName, LocalDate targetDate, int topN) {
        ensureConfigured();
        if (!StringUtils.hasText(playletName) || topN <= 0) {
            return List.of();
        }

        String searchKey = playletName.trim();
        adxRayAuthService.ensureSession();
        Map<String, String> template = resolveRankingMaterialSearchTemplate();
        Map<String, String> params = buildParams(template, targetDate);
        params.put(adxProperties.getCrawler().getPlayletNameParam(), searchKey);
        params.remove("playletId");
        params.put("sortBy", "EXPOSURE_NUM");
        params.put("isSimilar", "0");
        params.remove("onlyShowNew");
        // 按抓包要求走全周期检索，不加日期范围限制。
        params.remove("startDate");
        params.remove("endDate");
        params.remove("day");
        params.remove("date");
        params.put("pageId", "1");
        int pageSize = Math.max(1, topN);
        params.put("pageSize", String.valueOf(pageSize));

        log.info("Calling searchMaterial by searchKey={}, fullCycle=true, topN={}",
                searchKey, pageSize);
        JsonNode response = adxRayApiClient.postForm(
                adxProperties.getCrawler().getSearchMaterialPath(), params, 1, AdxRayRequestPacing.PLAYLET);
        List<ScrapedMaterial> materials = adxRayMaterialParser.parseMaterialsAllowMissingExternalId(response, pageSize);
        if (materials.isEmpty()) {
            return List.of();
        }
        if (adxProperties.getRankingCapture().isRequireNameMatch()) {
            List<ScrapedMaterial> matched = new ArrayList<>();
            for (ScrapedMaterial material : materials) {
                if (matchesSearchKey(material, searchKey)) {
                    matched.add(material);
                }
                if (matched.size() >= topN) {
                    break;
                }
            }
            return matched;
        }
        if (materials.size() <= topN) {
            return materials;
        }
        return new ArrayList<>(materials.subList(0, topN));
    }

    @Override
    public Optional<ScrapedMaterial> fetchTopMaterialByPlayletName(String playletName, LocalDate targetDate) {
        List<ScrapedMaterial> materials = fetchTopMaterialsByPlayletName(playletName, targetDate, 1);
        if (materials.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(materials.getFirst());
    }

    private boolean matchesSearchKey(ScrapedMaterial material, String searchKey) {
        if (!StringUtils.hasText(searchKey)) {
            return false;
        }
        String normalizedSearch = normalizeDramaName(searchKey);
        String normalizedResult = normalizeDramaName(material.getDramaName());
        if (!StringUtils.hasText(normalizedResult)) {
            return false;
        }
        return normalizedResult.contains(normalizedSearch) || normalizedSearch.contains(normalizedResult);
    }

    private String normalizeDramaName(String name) {
        return name.trim().replaceAll("\\s+", "");
    }

    private Map<String, String> resolvePlayletSearchTemplate() {
        Map<String, String> configured = adxProperties.getCrawler().getPlayletMaterialSearchParams();
        if (configured != null && !configured.isEmpty()) {
            return configured;
        }
        return adxProperties.getCrawler().getMaterialSearchParams();
    }

    private Map<String, String> resolveRankingMaterialSearchTemplate() {
        Map<String, String> configured = adxProperties.getCrawler().getRankingMaterialSearchParams();
        if (configured != null && !configured.isEmpty()) {
            return configured;
        }
        return resolvePlayletSearchTemplate();
    }

    private List<Long> fetchHotRankingPlayletIds(LocalDate targetDate) {
        // 业务要求：热力榜固定查询前一天，当天通常无完整数据。
        LocalDate rankingDay = targetDate.minusDays(1);
        Map<String, String> baseParams = buildParams(adxProperties.getCrawler().getPlayletHotRankingParams(), rankingDay);
        int pageSize = parsePositiveInt(baseParams.get("pageSize"), 50);
        Set<Long> playletIds = new LinkedHashSet<>();

        for (int pageId = 1; pageId <= 200; pageId++) {
            Map<String, String> pageParams = new HashMap<>(baseParams);
            pageParams.put("pageId", String.valueOf(pageId));
            pageParams.put("pageSize", String.valueOf(pageSize));

            JsonNode response = adxRayApiClient.postForm(
                    adxProperties.getCrawler().getPlayletHotRankingPath(), pageParams, pageId, AdxRayRequestPacing.PAGED);

            JsonNode content = response.path("content");
            if (!content.isArray() || content.isEmpty()) {
                break;
            }
            for (JsonNode item : content) {
                long playletId = item.path("playletId").asLong(0);
                if (playletId > 0) {
                    playletIds.add(playletId);
                }
            }
            int totalPage = response.path("page").path("totalPage").asInt(pageId);
            if (pageId >= totalPage) {
                break;
            }
        }

        log.info("Fetched {} playlet IDs from listHotRanking, rankingDay={}", playletIds.size(), rankingDay);
        return new ArrayList<>(playletIds);
    }

    private List<ScrapedMaterial> fetchPagedMaterials(Map<String, String> baseParams, int topN) {
        int pageSize = parsePositiveInt(baseParams.get("pageSize"), 40);
        int maxPages = Math.max(1, (topN + pageSize - 1) / pageSize + 20);
        List<ScrapedMaterial> allMaterials = new ArrayList<>();

        for (int pageId = 1; pageId <= maxPages && allMaterials.size() < topN; pageId++) {
            Map<String, String> pageParams = new HashMap<>(baseParams);
            pageParams.put("pageId", String.valueOf(pageId));
            pageParams.put("pageSize", String.valueOf(pageSize));

            AdxRayRequestPacing pacing = isHttpTriggered() ? AdxRayRequestPacing.NONE : AdxRayRequestPacing.PAGED;
            JsonNode response = adxRayApiClient.postForm(
                    adxProperties.getCrawler().getSearchMaterialPath(), pageParams, pageId, pacing);
            List<ScrapedMaterial> pageMaterials = adxRayMaterialParser.parseMaterials(response, pageSize);
            if (pageMaterials.isEmpty()) {
                break;
            }

            for (ScrapedMaterial material : pageMaterials) {
                if (material.getMaterialExternalId() == null || material.getMaterialExternalId().isBlank()) {
                    continue;
                }
                if (!StringUtils.hasText(material.getDramaName())) {
                    continue;
                }
                allMaterials.add(material);
                if (allMaterials.size() >= topN) {
                    break;
                }
            }

            if (pageMaterials.size() < pageSize) {
                break;
            }
        }

        if (allMaterials.size() <= topN) {
            return allMaterials;
        }
        return new ArrayList<>(allMaterials.subList(0, topN));
    }

    private List<ScrapedMaterial> fetchMaterialsByPlayletId(Map<String, String> materialTemplate, Long playletId, int topN) {
        Map<String, String> params = new HashMap<>(materialTemplate);
        params.put("playletId", String.valueOf(playletId));
        params.remove(adxProperties.getCrawler().getPlayletNameParam());
        return fetchPagedMaterials(params, topN);
    }

    private int parsePositiveInt(String value, int defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(value);
            return parsed > 0 ? parsed : defaultValue;
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    private boolean isHttpTriggered() {
        return RequestContextHolder.getRequestAttributes() != null;
    }

    private Map<String, String> buildParams(Map<String, String> template, LocalDate targetDate) {
        Map<String, String> params = new HashMap<>(template);
        String date = targetDate.toString();
        replacePlaceholder(params, "startDate", date);
        replacePlaceholder(params, "endDate", date);
        replacePlaceholder(params, "startTime", date);
        replacePlaceholder(params, "endTime", date);
        replacePlaceholder(params, "date", date);
        replacePlaceholder(params, "day", date);
        params.remove("sign");
        params.remove("thisTimes");
        return params;
    }

    private void replacePlaceholder(Map<String, String> params, String key, String value) {
        if (!params.containsKey(key)) {
            return;
        }
        String current = params.get(key);
        if ("${today}".equals(current) || "${now}".equals(current) || !StringUtils.hasText(current)) {
            params.put(key, value);
        }
    }

    private void ensureConfigured() {
        if (adxProperties.getAuth().isEnabled()) {
            if (!StringUtils.hasText(adxProperties.getAuth().getAccountId())
                    || !StringUtils.hasText(adxProperties.getAuth().getPassword())) {
                throw new IllegalStateException("adx.auth.account-id/password is required when auth.enabled=true");
            }
            if (!adxProperties.getAuth().getCaptchaOcr().isEnabled()) {
                throw new IllegalStateException("adx.auth.captcha-ocr.enabled must be true for automatic login");
            }
        } else if (!StringUtils.hasText(adxProperties.getCrawler().getCookie())) {
            throw new IllegalStateException(
                    "ADXray cookie is empty. Enable adx.auth or set adx.crawler.cookie manually.");
        }
        if (adxProperties.getCrawler().getMaterialSearchParams().isEmpty()) {
            throw new IllegalStateException(
                    "ADXray search params are empty. Configure adx.crawler.material-search-params");
        }
        if (!StringUtils.hasText(adxProperties.getCrawler().getPlayletHotRankingPath())) {
            throw new IllegalStateException(
                    "ADXray hot ranking path is empty. Configure adx.crawler.playlet-hot-ranking-path");
        }
        if (adxProperties.getCrawler().getPlayletHotRankingParams().isEmpty()) {
            throw new IllegalStateException(
                    "ADXray hot ranking params are empty. Configure adx.crawler.playlet-hot-ranking-params");
        }
    }
}
