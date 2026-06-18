package com.qzh.adx.material.client;

import com.qzh.adx.config.AdxProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * AdxRayAuthService类提供ADXray平台的认证服务
 * 包括会话管理、验证码处理、登录认证等功能
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdxRayAuthService {

    // 登录API路径
    private static final String LOGIN_PATH = "/api/user/login";
    // 验证码获取API路径
    private static final String VERIFY_CODE_PATH = "/api/user/getVerifyCode";


    // 依赖注入的配置和服务
    private final AdxProperties adxProperties;  // ADXray配置属性
    private final CaptchaOcrService captchaOcrService;  // 验证码OCR识别服务
    private final AdxRayHumanDelay humanDelay;  // 人为延迟服务
    // Cookie管理器，用于管理会话Cookie
    private final CookieManager cookieManager = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    // HTTP客户端，配置了Cookie处理器、连接超时和重定向策略
    private final HttpClient httpClient = HttpClient.newBuilder()
            .cookieHandler(cookieManager)
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    // 会话过期时间戳（毫秒）
    private volatile long sessionExpiresAtMs;
    // 验证码是否就绪标志
    private volatile boolean captchaReady;
    // 验证码获取时间戳（毫秒）
    private volatile long captchaFetchedAtMs;

    /**
     * 确保会话有效
     * 如果认证功能未启用或会话仍然有效，则直接返回
     * 否则执行OCR登录
     */
    public void ensureSession() {
        if (!adxProperties.getAuth().isEnabled()) {
            return;
        }
        if (System.currentTimeMillis() < sessionExpiresAtMs && hasSessionCookie()) {
            return;
        }
        if (!captchaOcrService.isEnabled()) {
            throw new IllegalStateException("adx.auth.captcha-ocr.enabled must be true for automatic login");
        }
        loginWithOcr();
    }

    /**
     * 使用OCR技术进行登录
     * 包含获取验证码、OCR识别、尝试登录等完整流程
     */
    public synchronized void loginWithOcr() {
/**
 * 使用OCR技术进行验证码识别并登录的代码
 * 包含重试机制和多候选验证码尝试
 */
// 从配置中获取验证码OCR相关属性
        AdxProperties.Auth.CaptchaOcr ocr = adxProperties.getAuth().getCaptchaOcr();
// 记录最后一次发生的异常
        Exception lastError = null;
// 获取最大尝试次数，至少为1
        int maxAttempts = Math.max(1, ocr.getMaxAttempts());

// 循环尝试登录，最多尝试maxAttempts次
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                // 如果不是第一次尝试，则在重试前暂停一段时间
                if (attempt > 1) {
                    humanDelay.pauseBeforeAction("OCR login retry " + attempt);
                }
                // 获取验证码图片路径
                Path captchaPath = fetchVerifyCodeImage();
                // 使用OCR服务识别验证码，获取多个候选结果
                java.util.List<String> candidates = captchaOcrService.recognizeCandidates(captchaPath);
                // 记录OCR尝试信息
                log.info("ADXray OCR login attempt {}/{}, candidates={}", attempt, maxAttempts, candidates);
                // 如果没有候选结果，抛出异常
                if (candidates.isEmpty()) {
                    throw new IllegalStateException("Captcha OCR result is empty");
                }
                // 记录候选验证码处理过程中的最后一个异常
                Exception candidateLastError = null;
                // 遍历所有候选验证码
                for (int i = 0; i < candidates.size(); i++) {
                    String verifyCode = candidates.get(i);
                    try {
                        // 使用当前候选验证码尝试登录
                        // 如果是第一个候选，使用原始方式；其他候选使用备用方式
                        loginInternal(verifyCode, i == 0, false);
                        return; // 登录成功，退出方法
                    } catch (Exception ex) {
                        candidateLastError = ex;
                        // 如果异常不是验证码错误，直接抛出
                        if (!isCaptchaError(ex)) {
                            throw ex;
                        }
                    }
                }
                // 标记验证码不可用
                captchaReady = false;
                // 如果有候选验证码处理过程中的异常，抛出它
                if (candidateLastError != null) {
                    throw candidateLastError;
                }
            } catch (Exception ex) {
                // 记录异常
                lastError = ex;
                captchaReady = false;
                // 记录警告日志
                log.warn("ADXray OCR login attempt {}/{} failed: {}", attempt, maxAttempts, ex.getMessage());
            }
        }

// 如果所有尝试都失败，构建错误信息并抛出异常
        String reason = lastError == null ? "unknown reason" : lastError.getMessage();
        throw new IllegalStateException("ADXray OCR login failed after " + maxAttempts + " attempts, last reason: " + reason, lastError);
    }

    /**
     * 内部登录方法
     * 处理登录参数构建、请求发送、响应验证等核心登录逻辑
     */
    private void loginInternal(String verifyCode, boolean requireCaptchaReady, boolean invalidateCaptchaOnError) {
        // 验证认证配置
        validateAuthConfig(adxProperties.getAuth());

        // 如果需要验证码且验证码会话无效，则设置验证码就绪状态为false并抛出异常
        if (requireCaptchaReady && !isCaptchaSessionValid()) {
            captchaReady = false;
            throw new IllegalStateException("Captcha session is not ready or expired");
        }
        // 如果验证码为空，则抛出异常
        if (!StringUtils.hasText(verifyCode)) {
            throw new IllegalStateException("Verify code is empty");
        }

        // 记录登录尝试的日志，包括会话cookie是否存在和验证码的存活时间
        log.info("ADXray login attempt, sessionCookiePresent={}, captchaAgeMs={}",
                hasSessionCookie(), System.currentTimeMillis() - captchaFetchedAtMs);

        // 构建登录参数map，包含账户ID、加密后的密码和验证码
        Map<String, String> loginParams = new HashMap<>();
        loginParams.put("accountId", adxProperties.getAuth().getAccountId());
        loginParams.put("password", AdxRaySignUtil.md5Password(adxProperties.getAuth().getPassword()));
        loginParams.put("vCode", verifyCode.trim());

        // 发送登录请求并获取响应
        JsonNode response = postFormInternal(LOGIN_PATH, loginParams);
        int statusCode = response.path("statusCode").asInt(-1);
        // 检查响应状态码
        if (statusCode != 200) {
            // 如果配置了在错误时使验证码失效，则设置验证码就绪状态为false
            if (invalidateCaptchaOnError) {
                captchaReady = false;
            }
            // 获取响应消息
            String msg = response.path("msg").stringValue();
            // 如果状态码为412，表示验证码错误，抛出异常并提示自动重试
            if (statusCode == 412) {
                throw new IllegalStateException("验证码错误，自动重试中");
            }
            // 其他错误状态码，抛出异常并包含状态码和错误信息
            throw new IllegalStateException("ADXray login failed, statusCode=" + statusCode + ", msg=" + msg);
        }
        // 登录成功，设置验证码就绪状态为false
        captchaReady = false;
        // 计算会话过期时间
        sessionExpiresAtMs = System.currentTimeMillis() + adxProperties.getAuth().getSessionTtlMinutes() * 60_000L;
        // 记录登录成功的日志，包括cookie信息（已做脱敏处理）
        log.info("ADXray login success, cookie={}", maskCookie(buildCookieHeaderFromManager()));
    }

    /**
     * 判断异常是否为验证码错误
     */
    private boolean isCaptchaError(Exception ex) {
        String message = ex.getMessage();
        return message != null && message.contains("验证码错误");
    }

    /**
     * 获取Cookie头部信息
     * 如果认证功能启用，确保会话有效后返回Cookie
     */
    public String getCookieHeader() {
        if (adxProperties.getAuth().isEnabled()) {
            ensureSession();
            return buildCookieHeaderFromManager();
        }
        return adxProperties.getCrawler().getCookie();
    }

    /**
     * 获取验证码图片
     * 处理HTTP请求、响应解析、图片保存等流程
     */
    private Path fetchVerifyCodeImage() {
        // 在获取验证码前添加人为延迟
        humanDelay.pauseBeforeAction("GET " + VERIFY_CODE_PATH);
        // 构建验证码请求URL，规范化URL路径
        String url = normalizeUrl(adxProperties.getCrawler().getBaseUrl(), VERIFY_CODE_PATH);
        // 创建HTTP GET请求，设置请求头和超时时间
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMillis(adxProperties.getCrawler().getReadTimeoutMs()))  // 设置读取超时时间
                .header("User-Agent", adxProperties.getCrawler().getUserAgent())           // 设置用户代理
                .header("Origin", adxProperties.getCrawler().getBaseUrl())                 // 设置源站点
                .header("Referer", authReferer())                                          // 设置引用页面
                .header("Content-Language", "zh-cn")                                       // 设置内容语言
                .header("X-Requested-With", "XMLHttpRequest")                              // 设置AJAX请求标识
                .header("S", AdxRaySignUtil.dailyHeaderS())                                // 设置每日签名
                .GET()                                                                     // 设置GET方法
                .build();                                                                  // 构建请求对象

        try {
            // 发送请求并获取响应
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            // 检查响应状态码，如果大于等于400则抛出异常
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("HTTP " + response.statusCode() + " fetching ADXray captcha");
            }

            // 解析验证码保存路径
            Path savePath = resolveCaptchaPath();
            // 获取响应体
            byte[] body = response.body();
            // 获取响应内容类型
            String contentType = response.headers().firstValue("Content-Type").orElse("");

            // 根据内容类型处理响应数据
            if (contentType.contains("json")) {
                // 如果是JSON格式，则从JSON中提取验证码
                saveCaptchaFromJson(new String(body, StandardCharsets.UTF_8), savePath);
            } else {
                // 直接保存字节数据
                Files.write(savePath, body);
            }

            // 记录验证码保存成功的日志
            log.info("ADXray captcha saved to {}", savePath.toAbsolutePath());
            // 标记验证码已准备好
            captchaReady = true;
            // 记录获取验证码的时间戳
            captchaFetchedAtMs = System.currentTimeMillis();
            return savePath;
        } catch (IOException ex) {
            // 处理IO异常
            throw new IllegalStateException("Failed to fetch ADXray captcha", ex);
        } catch (InterruptedException ex) {
            // 处理中断异常，恢复中断状态并抛出异常
            Thread.currentThread().interrupt();
            throw new IllegalStateException("ADXray captcha request interrupted", ex);
        }
    }

    /**
     * 解析并确定验证码保存路径
     */
    private Path resolveCaptchaPath() throws IOException {
        Path savePath = Path.of(adxProperties.getAuth().getCaptchaSavePath()).toAbsolutePath();
        Path parent = savePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        return savePath;
    }

    /**
     * 从JSON响应中保存验证码
     * 支持多种验证码格式（base64图片、URL、文本等）
     */
    private void saveCaptchaFromJson(String jsonBody, Path savePath) throws IOException, InterruptedException {
        JsonNode response = AdxRayJson.readTree(jsonBody);
        int statusCode = response.path("statusCode").asInt(-1);
        if (statusCode != 200 && statusCode != 0) {
            throw new IllegalStateException("ADXray verify code API error: " + response.path("msg").stringValue());
        }

        String captcha = response.path("content").stringValue();
        if (!StringUtils.hasText(captcha)) {
            throw new IllegalStateException("ADXray verify code response is empty");
        }

        if (captcha.startsWith("data:image")) {
            String base64 = captcha.substring(captcha.indexOf(',') + 1);
            Files.write(savePath, java.util.Base64.getDecoder().decode(base64));
        } else if (captcha.startsWith("http")) {
            humanDelay.pauseBeforeAction("GET captcha image url");
            HttpRequest request = HttpRequest.newBuilder(URI.create(captcha))
                    .GET()
                    .timeout(Duration.ofSeconds(15))
                    .build();
            HttpResponse<byte[]> imageResponse = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            Files.write(savePath, imageResponse.body());
        } else {
            Files.writeString(savePath, captcha, StandardCharsets.UTF_8);
        }
    }

    /**
     * 内部表单POST请求方法
     * 处理参数签名、请求构建、发送等流程
     */
    private JsonNode postFormInternal(String apiPath, Map<String, String> formParams) {
        // 登录验证码有效期很短，登录请求不再额外延迟，减少“验证码错误”概率。
        if (!LOGIN_PATH.equals(apiPath)) {
            humanDelay.pauseBeforeAction("POST " + apiPath);
        }
        String url = normalizeUrl(adxProperties.getCrawler().getBaseUrl(), apiPath);
        Map<String, String> signedParams = AdxRaySignUtil.withSignature(formParams);
        String body = signedParams.entrySet().stream()
                .map(entry -> encodeFormEntry(entry.getKey(), entry.getValue()))
                .collect(Collectors.joining("&"));

        /**
         * 发送HTTP请求并返回JSON响应
         */
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMillis(adxProperties.getCrawler().getReadTimeoutMs()))
                .header("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8")
                .header("User-Agent", adxProperties.getCrawler().getUserAgent())
                .header("Origin", adxProperties.getCrawler().getBaseUrl())
                .header("Referer", authReferer())
                .header("Content-Language", "zh-cn")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("S", AdxRaySignUtil.dailyHeaderS())
                /**
                 * 检查是否存在会话Cookie
                 */
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return sendJson(request);
        /**
         * 获取指定名称的Cookie值
         */
    }

    private JsonNode sendJson(HttpRequest request) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("HTTP " + response.statusCode() + " calling ADXray: " + response.body());
            }
            /**
             * 从Cookie管理器构建Cookie头部字符串
             */
            return AdxRayJson.readTree(response.body());
        } catch (IOException ex) {
            throw new IllegalStateException("ADXray HTTP request failed", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("ADXray HTTP request interrupted", ex);
            /**
             * 验证认证配置是否有效
             */
        }
    }

    private boolean hasSessionCookie() {
        return StringUtils.hasText(getCookieValue("SESSION"))
                || StringUtils.hasText(getCookieValue("tokenglobal"));
    }

    private String getCookieValue(String name) {
        /**
         * 编码表单条目
         */
        for (HttpCookie cookie : cookieManager.getCookieStore().get(URI.create(adxProperties.getCrawler().getBaseUrl()))) {
            if (name.equalsIgnoreCase(cookie.getName())) {
                return cookie.getValue();
            }
            /**
             * 规范化URL
             */
        }
        return null;
    }

    private String buildCookieHeaderFromManager() {
        return cookieManager.getCookieStore().get(URI.create(adxProperties.getCrawler().getBaseUrl())).stream()
                /**
                 * 隐藏Cookie敏感信息
                 */
                .map(cookie -> cookie.getName() + "=" + cookie.getValue())
                .collect(Collectors.joining("; "));
    }

    private void validateAuthConfig(AdxProperties.Auth auth) {
        if (!StringUtils.hasText(auth.getAccountId())) {
            throw new IllegalStateException("adx.auth.account-id is required when auth.enabled=true");
            /**
             * 获取认证请求的Referer
             */
        }
        if (!StringUtils.hasText(auth.getPassword())) {
            throw new IllegalStateException("adx.auth.password is required when auth.enabled=true");
        }
    }

    /**
     * 检查验证码会话是否有效
     */

    private String encodeFormEntry(String key, String value) {
        return URLEncoder.encode(key, StandardCharsets.UTF_8) + "=" + URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String normalizeUrl(String baseUrl, String apiPath) {
        String normalizedBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String normalizedPath = apiPath.startsWith("/") ? apiPath : "/" + apiPath;
        return normalizedBase + normalizedPath;
    }

    private String maskCookie(String cookie) {
        if (!StringUtils.hasText(cookie) || cookie.length() <= 16) {
            return "****";
        }
        return cookie.substring(0, 8) + "****" + cookie.substring(cookie.length() - 8);
    }

    private String authReferer() {
        String referer = adxProperties.getAuth().getLoginReferer();
        return StringUtils.hasText(referer) ? referer : adxProperties.getCrawler().getReferer();
    }

    private boolean isCaptchaSessionValid() {
        return captchaReady
                && captchaFetchedAtMs > 0
                && System.currentTimeMillis() - captchaFetchedAtMs <= 60_000L;
    }
}
