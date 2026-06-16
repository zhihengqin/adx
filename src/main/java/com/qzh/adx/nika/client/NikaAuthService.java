package com.qzh.adx.nika.client;

import com.qzh.adx.config.AdxProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class NikaAuthService {

    private final AdxProperties adxProperties;
    private final RestClient restClient = RestClient.create();

    private volatile String cachedToken;

    public String getAuthorizationHeader() {
        if (adxProperties.getNika().getAuth().isAutoLogin()) {
            return "Bearer " + ensureToken(false);
        }
        String staticToken = firstNonBlank(adxProperties.getNika().getAuth().getToken(), cachedToken);
        if (!StringUtils.hasText(staticToken)) {
            throw new IllegalStateException(
                    "Nika token is empty. Set adx.nika.auth.token or enable adx.nika.auth.auto-login");
        }
        return "Bearer " + stripBearerPrefix(staticToken);
    }

    public String refreshAuthorizationHeader() {
        if (!adxProperties.getNika().getAuth().isAutoLogin()) {
            String staticToken = firstNonBlank(adxProperties.getNika().getAuth().getToken(), cachedToken);
            if (!StringUtils.hasText(staticToken)) {
                throw new IllegalStateException("Nika token is empty and auto-login is disabled");
            }
            return "Bearer " + stripBearerPrefix(staticToken);
        }
        return "Bearer " + ensureToken(true);
    }

    private synchronized String ensureToken(boolean forceRefresh) {
        if (!forceRefresh && StringUtils.hasText(cachedToken)) {
            return cachedToken;
        }
        AdxProperties.Nika.Auth auth = adxProperties.getNika().getAuth();
        if (!StringUtils.hasText(auth.getUsername()) || !StringUtils.hasText(auth.getPassword())) {
            throw new IllegalStateException(
                    "adx.nika.auth.username/password is required when auto-login is enabled");
        }
        Map<String, String> payload = new HashMap<>();
        payload.put("username", auth.getUsername());
        payload.put("password", auth.getPassword());
        String loginUrl = normalizeUrl(adxProperties.getNika().getAuthBaseUrl(), auth.getLoginPath());
        try {
            JsonNode response = restClient.post()
                    .uri(loginUrl)
                    .body(payload)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
                        throw new IllegalStateException(
                                "Nika login HTTP error, status=" + resp.getStatusCode().value());
                    })
                    .body(JsonNode.class);
            if (response == null) {
                throw new IllegalStateException("Nika login response is empty");
            }
            int code = response.path("code").asInt(200);
            if (code != 200) {
                throw new IllegalStateException("Nika login failed, code=" + code + ", msg="
                        + response.path("msg").asText(""));
            }
            String token = parseToken(response.path("data"));
            if (!StringUtils.hasText(token)) {
                throw new IllegalStateException("Nika login success but token is missing");
            }
            cachedToken = token;
            log.info("Nika token refreshed, loginUrl={}", loginUrl);
            return token;
        } catch (RestClientResponseException ex) {
            throw new IllegalStateException(
                    "Nika login HTTP error, status=" + ex.getStatusCode() + ", body=" + ex.getResponseBodyAsString(), ex);
        }
    }

    private String parseToken(JsonNode dataNode) {
        if (dataNode == null || dataNode.isMissingNode() || dataNode.isNull()) {
            return null;
        }
        if (dataNode.isTextual()) {
            return stripBearerPrefix(dataNode.asText());
        }
        String token = firstNonBlank(
                dataNode.path("token").asText(null),
                dataNode.path("access_token").asText(null),
                dataNode.path("accessToken").asText(null));
        return stripBearerPrefix(token);
    }

    private String stripBearerPrefix(String token) {
        if (!StringUtils.hasText(token)) {
            return token;
        }
        String trimmed = token.trim();
        if (trimmed.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return trimmed.substring(7).trim();
        }
        return trimmed;
    }

    private String normalizeUrl(String baseUrl, String apiPath) {
        if (!StringUtils.hasText(baseUrl)) {
            throw new IllegalStateException("adx.nika.auth-base-url is empty");
        }
        String normalizedBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String normalizedPath = apiPath.startsWith("/") ? apiPath : "/" + apiPath;
        return normalizedBase + normalizedPath;
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }
}
