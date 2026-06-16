package com.qzh.adx.nika.client;

import com.qzh.adx.config.AdxProperties;
import com.qzh.adx.nika.domain.dto.NikaHighlightSubmitRequest;
import com.qzh.adx.nika.domain.dto.NikaSocketMessageRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

@Slf4j
@Component
@RequiredArgsConstructor
public class NikaApiClient {

    private final AdxProperties adxProperties;
    private final NikaAuthService nikaAuthService;
    private final RestClient restClient = RestClient.create();

    public JsonNode submitMediaKit(NikaHighlightSubmitRequest request) {
        String url = normalizeUrl(adxProperties.getNika().getAiBaseUrl(), adxProperties.getNika().getAi().getSubmitPath());
        return postWithBearerRetry(url, request);
    }

    public JsonNode pollMediaKit() {
        String url = normalizeUrl(adxProperties.getNika().getAiBaseUrl(), adxProperties.getNika().getAi().getPollPath());
        return postWithBearerRetry(url, null);
    }

    public JsonNode sendSocketMessage(NikaSocketMessageRequest request) {
        String url = normalizeUrl(adxProperties.getNika().getSocketBaseUrl(), adxProperties.getNika().getSocket().getSendPath());
        return postSocket(url, request);
    }

    private JsonNode postWithBearerRetry(String url, Object body) {
        String authorization = nikaAuthService.getAuthorizationHeader();
        try {
            return executePost(url, body, authorization, null);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 401 && adxProperties.getNika().getAuth().isAutoLogin()) {
                log.warn("Nika API got 401, retry once with refreshed token, url={}", url);
                String refreshedAuthorization = nikaAuthService.refreshAuthorizationHeader();
                return executePost(url, body, refreshedAuthorization, null);
            }
            throw ex;
        }
    }

    private JsonNode postSocket(String url, Object body) {
        if (adxProperties.getNika().getSocket().isUseInnerAuth()) {
            return executePost(url, body, null, "inner");
        }
        String authorization = nikaAuthService.getAuthorizationHeader();
        return executePost(url, body, authorization, null);
    }

    private JsonNode executePost(String url, Object body, String authorization, String fromSource) {
        try {
            RestClient.RequestBodySpec request = restClient.post().uri(url);
            if (StringUtils.hasText(authorization)) {
                request.header(HttpHeaders.AUTHORIZATION, authorization);
            }
            if (StringUtils.hasText(fromSource)) {
                request.header("from-source", fromSource);
            }
            RestClient.ResponseSpec responseSpec = body == null
                    ? request.retrieve()
                    : request.body(body).retrieve();
            return responseSpec
                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
                        throw new IllegalStateException("Nika API HTTP error, status="
                                + resp.getStatusCode().value() + ", url=" + url);
                    })
                    .body(JsonNode.class);
        } catch (RestClientResponseException ex) {
            throw new IllegalStateException("Nika API request failed, status="
                    + ex.getStatusCode() + ", url=" + url + ", body=" + ex.getResponseBodyAsString(), ex);
        }
    }

    private String normalizeUrl(String baseUrl, String apiPath) {
        if (!StringUtils.hasText(baseUrl)) {
            throw new IllegalStateException("Nika baseUrl is empty for path: " + apiPath);
        }
        String normalizedBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String normalizedPath = apiPath.startsWith("/") ? apiPath : "/" + apiPath;
        return normalizedBase + normalizedPath;
    }
}
