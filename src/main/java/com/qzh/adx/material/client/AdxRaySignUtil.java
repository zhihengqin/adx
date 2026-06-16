package com.qzh.adx.material.client;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * ADXray 前端 sign 算法（module 25288.computeSignByParams）的 Java 复刻。
 */
public final class AdxRaySignUtil {

    private static final String SIGN_SECRET = "&key=g:%w0k7&q1v9^tRnLz!M";

    private AdxRaySignUtil() {
    }

    public static Map<String, String> withSignature(Map<String, String> source) {
        Map<String, String> params = normalizeParams(source);
        params.remove("sign");
        params.put("thisTimes", String.valueOf(System.currentTimeMillis()));
        params.put("sign", computeSign(params));
        return params;
    }

    public static String computeSign(Map<String, String> params) {
        List<String> keys = new ArrayList<>(params.keySet());
        Collections.sort(keys);

        StringBuilder builder = new StringBuilder();
        for (String key : keys) {
            String value = formatSignValue(params.get(key));
            if (builder.isEmpty()) {
                builder.append(key).append('=').append(value);
            } else {
                builder.append('&').append(key).append('=').append(value);
            }
        }
        builder.append(SIGN_SECRET);
        return md5Hex(builder.toString()).toUpperCase(Locale.ROOT);
    }

    /**
     * 请求头 S = MD5(new Date().toLocaleDateString())，与浏览器 zh-CN 格式一致。
     */
    public static String dailyHeaderS() {
        LocalDate now = LocalDate.now();
        String dateText = now.getYear() + "/" + now.getMonthValue() + "/" + now.getDayOfMonth();
        return md5Hex(dateText);
    }

    public static String md5Hex(String plainText) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] hash = digest.digest(plainText.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                builder.append(String.format("%02x", value));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("MD5 algorithm unavailable", ex);
        }
    }

    public static String md5Password(String plainPassword) {
        return md5Hex(plainPassword);
    }

    private static Map<String, String> normalizeParams(Map<String, String> source) {
        Map<String, String> params = new HashMap<>();
        source.forEach((key, value) -> {
            if (key == null) {
                return;
            }
            if (value == null || "null".equalsIgnoreCase(value) || "undefined".equalsIgnoreCase(value)) {
                params.put(key, "");
            } else {
                params.put(key, value);
            }
        });
        return params;
    }

    private static String formatSignValue(String rawValue) {
        if (rawValue == null || "null".equalsIgnoreCase(rawValue) || "undefined".equalsIgnoreCase(rawValue)) {
            return "";
        }
        String encoded = URLEncoder.encode(rawValue, StandardCharsets.UTF_8);
        return URLDecoder.decode(encoded, StandardCharsets.UTF_8);
    }
}
