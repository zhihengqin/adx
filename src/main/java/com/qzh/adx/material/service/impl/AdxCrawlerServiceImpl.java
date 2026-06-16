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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
        ensureConfigured();

        Map<String, String> params = buildParams(adxProperties.getCrawler().getMaterialSearchParams(), targetDate);
        log.info("Calling searchMaterial, targetDate={}, topN={}, params={}", targetDate, topN, params.keySet());

        adxRayAuthService.ensureSession();
        JsonNode countResponse = safePost(adxProperties.getCrawler().getSearchIndustryCountPath(), params);
        if (countResponse != null) {
            log.info("searchIndustryCount response statusCode={}, content={}",
                    countResponse.path("statusCode").asInt(-1), countResponse.path("content"));
        }

        List<ScrapedMaterial> materials = fetchPagedMaterials(params, topN);
        log.info("searchMaterial parsed {} unique materials", materials.size());
        return materials;
    }

    @Override
    public Optional<ScrapedMaterial> fetchTopMaterialByPlayletName(String playletName, LocalDate targetDate) {
        ensureConfigured();
        if (!StringUtils.hasText(playletName)) {
            return Optional.empty();
        }

        Map<String, String> template = resolvePlayletSearchTemplate();
        Map<String, String> params = buildParams(template, targetDate);
        params.put(adxProperties.getCrawler().getPlayletNameParam(), playletName.trim());
        params.put("pageId", "1");
        int pageSize = Math.max(1, adxProperties.getRankingCapture().getSearchPageSize());
        params.put("pageSize", String.valueOf(pageSize));

        adxRayAuthService.ensureSession();
        String searchKey = playletName.trim();
        log.info("Calling searchMaterial by searchKey={}, targetDate={}", searchKey, targetDate);
        JsonNode response = adxRayApiClient.postForm(
                adxProperties.getCrawler().getSearchMaterialPath(), params, 1, AdxRayRequestPacing.PLAYLET);
        List<ScrapedMaterial> materials = adxRayMaterialParser.parseMaterials(response,
                adxProperties.getRankingCapture().getSearchPageSize());
        Optional<ScrapedMaterial> topMaterial = pickTopMaterialForSearchKey(materials, searchKey);
        if (topMaterial.isEmpty()) {
            log.info("No matching ADX material for searchKey={}, parsedCount={}", searchKey, materials.size());
            return Optional.empty();
        }
        return topMaterial;
    }

    private Optional<ScrapedMaterial> pickTopMaterialForSearchKey(List<ScrapedMaterial> materials, String searchKey) {
        if (materials.isEmpty()) {
            return Optional.empty();
        }
        if (!adxProperties.getRankingCapture().isRequireNameMatch()) {
            return Optional.of(materials.getFirst());
        }
        for (ScrapedMaterial material : materials) {
            if (matchesSearchKey(material, searchKey)) {
                return Optional.of(material);
            }
        }
        ScrapedMaterial first = materials.getFirst();
        log.warn("ADX searchKey={} has {} results but none matched playletName, firstResult={}",
                searchKey, materials.size(), first.getDramaName());
        return Optional.empty();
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

    private List<ScrapedMaterial> fetchPagedMaterials(Map<String, String> baseParams, int topN) {
        int pageSize = parsePositiveInt(baseParams.get("pageSize"), 40);
        int maxPages = Math.max(1, (topN + pageSize - 1) / pageSize + 20);
        Map<String, ScrapedMaterial> uniqueMaterials = new LinkedHashMap<>();

        for (int pageId = 1; pageId <= maxPages && uniqueMaterials.size() < topN; pageId++) {
            Map<String, String> pageParams = new HashMap<>(baseParams);
            pageParams.put("pageId", String.valueOf(pageId));
            pageParams.put("pageSize", String.valueOf(pageSize));

            JsonNode response = adxRayApiClient.postForm(
                    adxProperties.getCrawler().getSearchMaterialPath(), pageParams, pageId);
            List<ScrapedMaterial> pageMaterials = adxRayMaterialParser.parseMaterials(response, pageSize);
            if (pageMaterials.isEmpty()) {
                break;
            }

            for (ScrapedMaterial material : pageMaterials) {
                if (material.getMaterialExternalId() != null && !material.getMaterialExternalId().isBlank()) {
                    uniqueMaterials.putIfAbsent(material.getMaterialExternalId(), material);
                }
                if (uniqueMaterials.size() >= topN) {
                    break;
                }
            }

            if (pageMaterials.size() < pageSize) {
                break;
            }
        }

        List<ScrapedMaterial> result = new ArrayList<>(uniqueMaterials.values());
        if (result.size() <= topN) {
            return result;
        }
        return result.subList(0, topN);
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

    private Map<String, String> buildParams(Map<String, String> template, LocalDate targetDate) {
        Map<String, String> params = new HashMap<>(template);
        String date = targetDate.toString();
        replacePlaceholder(params, "startDate", date);
        replacePlaceholder(params, "endDate", date);
        replacePlaceholder(params, "startTime", date);
        replacePlaceholder(params, "endTime", date);
        replacePlaceholder(params, "date", date);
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

    private JsonNode safePost(String apiPath, Map<String, String> params) {
        try {
            return adxRayApiClient.postForm(apiPath, params);
        } catch (Exception ex) {
            log.warn("Optional ADXray API call failed: path={}, reason={}", apiPath, ex.getMessage());
            return null;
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
    }
}
