package com.qzh.adx.material.client;

import com.qzh.adx.config.AdxProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

import java.util.Locale;
import java.util.Map;

/**
 * ADXRay API客户端，用于与ADXRay服务进行HTTP通信
 * 提供表单提交功能，并处理认证、签名、请求延迟等逻辑
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdxRayApiClient {

    /**
     * ADXRay配置属性
     */
    private final AdxProperties adxProperties;
    /**
     * ADXRay认证服务
     */
    private final AdxRayAuthService adxRayAuthService;
    /**
     * 人工延迟服务，用于模拟人类操作行为
     */
    private final AdxRayHumanDelay humanDelay;
    /**
     * REST客户端，用于发送HTTP请求
     */
    private final RestClient restClient = RestClient.create();

    /**
     * 发送表单POST请求到指定API路径，使用默认分页和请求节奏设置
     *
     * @param apiPath    API路径
     * @param formParams 表单参数
     * @return API返回的JSON数据
     */
    public JsonNode postForm(String apiPath, Map<String, String> formParams) {
        return postForm(apiPath, formParams, 1, AdxRayRequestPacing.NORMAL);
    }

    /**
     * 发送表单POST请求到指定API路径，使用指定分页ID和默认请求节奏设置
     *
     * @param apiPath    API路径
     * @param formParams 表单参数
     * @param pageId     分页ID
     * @return API返回的JSON数据
     */
    public JsonNode postForm(String apiPath, Map<String, String> formParams, int pageId) {
        return postForm(apiPath, formParams, pageId, AdxRayRequestPacing.PAGED);
    }

    /**
     * 发送表单POST请求到指定API路径，支持自定义分页和请求节奏
     *
     * @param apiPath    API路径
     * @param formParams 表单参数
     * @param pageId     分页ID
     * @param pacing     请求节奏类型
     * @return API返回的JSON数据
     */
    public JsonNode postForm(String apiPath, Map<String, String> formParams, int pageId,
                             AdxRayRequestPacing pacing) {
        // 根据请求节奏类型执行不同的延迟处理
        switch (pacing) {
            case NONE -> {
                // 手动触发时可关闭延迟以提升速度
            }
            case PLAYLET -> humanDelay.pauseBeforePlayletSearch("POST " + apiPath + " playletSearch");
            case PAGED -> humanDelay.pauseBeforePagedAction("POST " + apiPath, pageId);
            default -> humanDelay.pauseBeforeAction("POST " + apiPath);
        }
        // 确保会话有效
        adxRayAuthService.ensureSession();
        // 为请求参数添加签名
        Map<String, String> signedParams = AdxRaySignUtil.withSignature(formParams);

        // 规范化URL
        String url = normalizeUrl(adxProperties.getCrawler().getBaseUrl(), apiPath);
        // 构建请求体
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        signedParams.forEach(body::add);

        try {
            // 构建POST请求
            RestClient.RequestBodySpec request = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED);

            // 应用浏览器风格的请求头
            applyBrowserLikeHeaders(request);

            // 发送请求并获取响应
            JsonNode response = request.body(body)
                    .retrieve()
                    .body(JsonNode.class);

            // 检查响应是否为空
            if (response == null) {
                throw new IllegalStateException("Empty response from ADXray API: " + url);
            }
            // 检查响应状态码
            JsonNode statusNode = response.path("statusCode");
            // 从JSON响应中获取状态码，如果节点不存在则返回-1
            int statusCode = statusNode.asInt(-1);
            // 检查状态码节点是否存在、不为null，并且不等于200或0
            if (!statusNode.isMissingNode() && !statusNode.isNull() && statusCode != 200 && statusCode != 0) {
                // 从响应中获取错误信息
                String msg = response.path("msg").stringValue();
                // 如果错误信息为null或空白字符串，则设置为"unknown error"
                if (msg == null || msg.isBlank()) {
                    msg = "unknown error";
                }
                // 抛出包含状态码和错误信息的非法状态异常
                throw new IllegalStateException("ADXray API error, statusCode=" + statusCode + ", msg=" + msg);
            }
            // 如果状态码正常，返回响应对象
            return response;
        } catch (RestClientResponseException ex) {
            // 捕获REST客户端响应异常，并包装为包含URL和状态码的非法状态异常
            throw new IllegalStateException("HTTP error calling ADXray API: " + url + ", status=" + ex.getStatusCode(), ex);
        }
    }

    /**
     * 应用浏览器风格的请求头
     *
     * @param request REST客户端请求规范
     */
    private void applyBrowserLikeHeaders(RestClient.RequestBodySpec request) {
        // 获取Cookie
        String cookie = adxRayAuthService.getCookieHeader();
        // 设置基本请求头
        request.header(HttpHeaders.USER_AGENT, adxProperties.getCrawler().getUserAgent());
        // 设置HTTP请求头信息
        request.header(HttpHeaders.COOKIE, cookie); // 设置Cookie请求头
        request.header(HttpHeaders.ORIGIN, adxProperties.getCrawler().getBaseUrl()); // 设置Origin请求头
        request.header(HttpHeaders.REFERER, adxProperties.getCrawler().getReferer()); // 设置Referer请求头
        request.header(HttpHeaders.ACCEPT, "application/json, text/plain, */*"); // 设置Accept请求头，指定可接受的响应类型
        request.header(HttpHeaders.ACCEPT_LANGUAGE, "zh-CN,zh;q=0.9,en;q=0.8"); // 设置Accept-Language请求头，指定可接受的语言
        request.header("X-Requested-With", "XMLHttpRequest"); // 设置X-Requested-With请求头，标识为Ajax请求
        request.header("Content-Language", "zh-cn"); // 设置Content-Language请求头，指定内容语言
        request.header("S", AdxRaySignUtil.dailyHeaderS()); // 设置自定义S请求头

        // 提取并设置token相关请求头
        String tokenGlobal = extractCookieValue(cookie, "tokenglobal"); // 从Cookie中提取tokenglobal值
        if (StringUtils.hasText(tokenGlobal)) { // 检查tokenGlobal是否非空
            request.header("token", tokenGlobal); // 设置token请求头
            request.header("tokenglobal", tokenGlobal); // 设置tokenglobal请求头
            request.header("x-token", tokenGlobal); // 设置x-token请求头
        }

        // 添加额外的请求头
        if (!CollectionUtils.isEmpty(adxProperties.getCrawler().getExtraHeaders())) {
            // 遍历爬虫配置中的额外请求头
            // 获取adxProperties中的crawler配置，然后获取其extraHeaders集合
            // 使用forEach对每个请求头进行处理
            adxProperties.getCrawler().getExtraHeaders().forEach((k, v) -> {
                // 检查请求头的键(k)和值(v)是否为空或空白
                if (StringUtils.hasText(k) && StringUtils.hasText(v)) {
                    // 如果键和值都有效，则将其添加到请求中
                    request.header(k, v);
                }
            });
        }
    }

    /**
     * 从Cookie字符串中提取指定键的值
     *
     * @param cookie Cookie字符串
     * @return 对应的值，如果未找到则返回null
     * @key 要提取的键
     */
    private String extractCookieValue(String cookie, String key) {
        /**
         * 检查cookie和key是否为空，如果任一为空则返回null
         * 使用StringUtils.hasText方法进行判断，确保字符串不为null且不为空字符串
         */
        if (!StringUtils.hasText(cookie) || !StringUtils.hasText(key)) {
            return null;
        }
        // 分割Cookie字符串，使用分号作为分隔符，将cookie分割成多个部分
        String[] parts = cookie.split(";");
        // 将key转换为小写并加上等号，作为要查找的前缀
        String prefix = key.toLowerCase(Locale.ROOT) + "=";
        // 查找匹配的键值对
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                return trimmed.substring(prefix.length());
            }
        }
        return null;
    }

    /**
     * 规范化URL，确保格式正确
     *
     * @param baseUrl 基础URL
     * @param apiPath API路径
     * @return 规范化后的完整URL
     */
    private String normalizeUrl(String baseUrl, String apiPath) {
        // 如果已经是完整URL，直接返回
        if (apiPath.startsWith("http")) {
            return apiPath;
        }
        // 移除基础URL末尾的斜杠（如果有）
        String normalizedBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        // 确保API路径以斜杠开头
        String normalizedPath = apiPath.startsWith("/") ? apiPath : "/" + apiPath;
        return normalizedBase + normalizedPath;
    }
}
