package com.qzh.adx.nika.client;

import com.qzh.adx.config.AdxProperties;
import com.qzh.adx.nika.domain.dto.AdxFetchMaterialRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class NikaGatewayClient {

    private final AdxProperties adxProperties;
    private static final JsonMapper OBJECT_MAPPER = JsonMapper.builder().build();

    public Map<String, Object> fetchMaterialVideoUrl(AdxFetchMaterialRequest request) {
        AdxProperties.Nika nika = adxProperties.getNika();
        String url = nika.isUseGateway()
                ? resolveUrl(nika.getGatewayBaseUrl(), nika.getGatewayFetchMaterialPath())
                : resolveUrl(nika.getDirectBaseUrl(), nika.getDirectFetchMaterialPath());
        boolean scoped = request != null && request.hasScopeFilter();
        int readTimeoutMs = scoped
                ? Math.max(1000, nika.getScopedReadTimeoutMs())
                : Math.max(1000, nika.getReadTimeoutMs());
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(nika.getConnectTimeoutMs()))
                .build();
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMillis(readTimeoutMs))
                .header("Content-Type", "application/json");
        if (scoped) {
            requestBuilder.POST(HttpRequest.BodyPublishers.ofString(toJson(request)));
        } else {
            requestBuilder.POST(HttpRequest.BodyPublishers.noBody());
        }
        try {
            log.info("Calling NiKa fetch/material, url={}, scoped={}, dramaName={}, adxIdCount={}",
                    url, scoped,
                    scoped ? request.getDramaName() : null,
                    scoped && request.getAdxIds() != null ? request.getAdxIds().size() : 0);
            HttpResponse<String> response = client.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
            String body = response.body();
            log.info("NiKa fetch/material response, scoped={}, status={}, bodyLength={}",
                    scoped, response.statusCode(), body == null ? 0 : body.length());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("HTTP " + response.statusCode() + ": " + body);
            }
            return parseAjaxResult(body);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to call NiKa fetch/material: " + ex.getMessage(), ex);
        }
    }

    private String toJson(AdxFetchMaterialRequest request) {
        try {
            return OBJECT_MAPPER.writeValueAsString(request);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize NiKa fetch/material request", ex);
        }
    }

    private Map<String, Object> parseAjaxResult(String body) {
        if (!StringUtils.hasText(body)) {
            return Map.of();
        }
        try {
            JsonNode root = OBJECT_MAPPER.readTree(body);
            Integer code = root.has("code") ? root.get("code").asInt() : null;
            if (code != null && code != 200) {
                String msg = root.has("msg") ? root.get("msg").asText() : "unknown error";
                throw new IllegalStateException("NiKa business error code=" + code + ", msg=" + msg);
            }
            Map<String, Object> result = new HashMap<>();
            result.put("code", code);
            if (root.has("msg")) {
                result.put("msg", root.get("msg").asText());
            }
            if (root.has("data") && !root.get("data").isNull()) {
                result.put("data", OBJECT_MAPPER.convertValue(root.get("data"), Map.class));
            }
            return result;
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse NiKa response: " + body, ex);
        }
    }

    private String resolveUrl(String baseUrl, String path) {
        String base = baseUrl == null ? "" : baseUrl.trim();
        String suffix = path == null ? "" : path.trim();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (!suffix.startsWith("/")) {
            suffix = "/" + suffix;
        }
        return base + suffix;
    }
}
