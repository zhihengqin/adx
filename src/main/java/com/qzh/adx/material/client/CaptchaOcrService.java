package com.qzh.adx.material.client;

import com.qzh.adx.config.AdxProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class CaptchaOcrService {

    private final AdxProperties adxProperties;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public boolean isEnabled() {
        return adxProperties.getAuth().getCaptchaOcr().isEnabled();
    }

    public List<String> recognizeCandidates(Path captchaPath) {
        AdxProperties.Auth.CaptchaOcr ocr = adxProperties.getAuth().getCaptchaOcr();
        if (!ocr.isEnabled()) {
            throw new IllegalStateException("Captcha OCR is disabled");
        }
        if (!StringUtils.hasText(ocr.getUrl())) {
            throw new IllegalStateException("adx.auth.captcha-ocr.url is required");
        }
        return recognizeHttpCandidates(captchaPath, ocr);
    }

    private List<String> recognizeHttpCandidates(Path captchaPath, AdxProperties.Auth.CaptchaOcr ocr) {
        try {
            String imageBase64 = Base64.getEncoder().encodeToString(Files.readAllBytes(captchaPath));
            String body = "{\"" + jsonEscape(ocr.getImageParamName()) + "\":\"" + jsonEscape(imageBase64) + "\"}";

            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(ocr.getUrl()))
                    .timeout(Duration.ofMillis(adxProperties.getCrawler().getReadTimeoutMs()))
                    .header("Content-Type", "application/json;charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));

            if (!CollectionUtils.isEmpty(ocr.getHeaders())) {
                ocr.getHeaders().forEach((key, value) -> {
                    if (StringUtils.hasText(key) && StringUtils.hasText(value)) {
                        builder.header(key, value);
                    }
                });
            }

            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("HTTP " + response.statusCode() + " calling captcha OCR");
            }

            String code = extractCode(response.body(), ocr.getResultPath());
            if (!StringUtils.hasText(code)) {
                throw new IllegalStateException("Captcha OCR result is empty");
            }
            List<String> candidates = extractCandidates(response.body(), ocr.getResultPath());
            if (candidates.isEmpty()) {
                candidates = List.of(normalizeCode(code));
            }
            log.info("HTTP captcha OCR candidates={}", candidates);
            return candidates;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read captcha image or call OCR", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Captcha OCR request interrupted", ex);
        }
    }

    private String normalizeCode(String code) {
        if (code == null) {
            return null;
        }
        return code.replaceAll("[^A-Za-z0-9]", "").toUpperCase();
    }

    private String extractCode(String jsonBody, String resultPath) {
        JsonNode root = AdxRayJson.readTree(jsonBody);
        String configured = textAtPath(root, resultPath);
        if (StringUtils.hasText(configured)) {
            return configured;
        }
        for (String fallbackPath : new String[]{"data.text", "data.code", "result", "text", "code"}) {
            String fallback = textAtPath(root, fallbackPath);
            if (StringUtils.hasText(fallback)) {
                return fallback;
            }
        }
        return null;
    }

    private List<String> extractCandidates(String jsonBody, String resultPath) {
        JsonNode root = AdxRayJson.readTree(jsonBody);
        Set<String> result = new LinkedHashSet<>();
        addCandidate(result, textAtPath(root, resultPath));
        JsonNode candidatesNode = valueAtPath(root, "data.candidates");
        if (candidatesNode != null && candidatesNode.isArray()) {
            for (JsonNode item : candidatesNode) {
                addCandidate(result, item.stringValue());
            }
        }
        return new ArrayList<>(result);
    }

    private void addCandidate(Set<String> result, String value) {
        String normalized = normalizeCode(value);
        if (StringUtils.hasText(normalized)) {
            result.add(normalized);
        }
    }

    private JsonNode valueAtPath(JsonNode root, String path) {
        JsonNode current = root;
        for (String segment : path.split("\\.")) {
            if (current == null || current.isMissingNode() || current.isNull()) {
                return null;
            }
            current = current.path(segment);
        }
        return current;
    }

    private String textAtPath(JsonNode root, String path) {
        if (!StringUtils.hasText(path)) {
            return null;
        }
        JsonNode current = root;
        for (String segment : path.split("\\.")) {
            if (current == null || current.isMissingNode() || current.isNull()) {
                return null;
            }
            current = current.path(segment);
        }
        if (current == null || current.isMissingNode() || current.isNull()) {
            return null;
        }
        String text = current.stringValue();
        return text == null ? current.toString() : text;
    }

    private String jsonEscape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
