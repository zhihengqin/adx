package com.qzh.adx.material.client;

import tools.jackson.databind.JsonNode;
import com.qzh.adx.material.domain.dto.ScrapedMaterial;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Component
public class AdxRayMaterialParser {

    private static final DateTimeFormatter[] DATE_TIME_FORMATTERS = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd")
    };

    public List<ScrapedMaterial> parseMaterials(JsonNode response, int topN) {
        return parseMaterials(response, topN, true);
    }

    public List<ScrapedMaterial> parseMaterialsAllowMissingExternalId(JsonNode response, int topN) {
        return parseMaterials(response, topN, false);
    }

    private List<ScrapedMaterial> parseMaterials(JsonNode response, int topN, boolean requireExternalId) {
        JsonNode listNode = findListNode(response);
        if (listNode == null || !listNode.isArray()) {
            return List.of();
        }

        List<ScrapedMaterial> materials = new ArrayList<>();
        for (JsonNode item : listNode) {
            ScrapedMaterial material = toScrapedMaterial(item);
            if (!requireExternalId || (material.getMaterialExternalId() != null && !material.getMaterialExternalId().isBlank())) {
                materials.add(material);
            }
        }

        materials.sort(Comparator.comparing(ScrapedMaterial::getExposure, Comparator.nullsLast(Comparator.reverseOrder())));
        if (materials.size() <= topN) {
            return materials;
        }
        return new ArrayList<>(materials.subList(0, topN));
    }

    private JsonNode findListNode(JsonNode response) {
        JsonNode content = response.path("content");
        if (content.isMissingNode() || content.isNull()) {
            content = response.path("data");
        }
        if (content.isObject()) {
            for (String field : List.of("searchList", "list", "records", "rows", "materialList", "data")) {
                JsonNode candidate = content.path(field);
                if (candidate.isArray()) {
                    return candidate;
                }
            }
        }
        if (content.isArray()) {
            return content;
        }
        for (String field : List.of("searchList", "list", "records", "rows")) {
            JsonNode candidate = response.path(field);
            if (candidate.isArray()) {
                return candidate;
            }
        }
        return null;
    }

    private ScrapedMaterial toScrapedMaterial(JsonNode item) {
        ScrapedMaterial material = new ScrapedMaterial();
        material.setMaterialExternalId(firstText(item,
                "materialId", "id", "creativeId", "material_id", "materialNo"));
        material.setDramaExternalId(firstText(item,
                "playletId", "dramaId", "productId", "shortPlayId", "playlet_id"));
        // 素材名称只认 ADX 接口里的短剧字段：
        // 1) playletName
        // 2) materialPlaylets.name
        // 其他字段（如 productName）不再兜底，避免把非素材名当作素材名。
        material.setDramaName(firstText(item,
                "playletName", "materialPlaylets.name"));
        material.setDramaType(firstText(item,
                "playletType", "playletTag", "materialPlaylets.playletTag", "dramaType", "industryType",
                "industryName", "categoryName", "industries"));
        material.setVideoLink(firstText(item,
                "videoList", "videoUrl", "materialUrl", "materialVideoUrl", "downloadUrl", "creative.downloadUrl"));
        material.setVideoWidth(firstInt(item,
                "materialWidth", "width", "videoWidth", "creative.width"));
        material.setVideoHeight(firstInt(item,
                "materialHigh", "materialHeight", "height", "videoHeight", "creative.height"));
        material.setCopyrightOwner(firstText(item,
                "creative.publisherName", "copyrightOwner", "copyright", "companyName", "publisher",
                "copyrightName"));
        material.setOnlineTime(parseDateTime(firstText(item,
                "onlineTime", "materialFirstSeen", "materialPlaylets.firstSeen", "creative.firstSeen",
                "releaseTime", "publishTime", "launchTime", "firstSeenTime")));
        material.setExposure(firstLong(item,
                "exposureNum", "exposure", "exposureCount", "showCount", "impression", "viewCount", "playCount"));
        return material;
    }

    private String firstText(JsonNode node, String... fields) {
        for (String field : fields) {
            String text = textAtPath(node, field);
            if (text != null && !text.isBlank()) {
                return text;
            }
        }
        return null;
    }

    private Long firstLong(JsonNode node, String... fields) {
        for (String field : fields) {
            JsonNode value = node.path(field);
            if (!value.isMissingNode() && !value.isNull() && value.isNumber()) {
                return value.asLong();
            }
            if (!value.isMissingNode() && !value.isNull()) {
                String text = value.stringValue();
                if (text == null) {
                    text = value.toString();
                }
                if (!text.isBlank()) {
                    try {
                        return Long.parseLong(text.replace(",", ""));
                    } catch (NumberFormatException ignored) {
                        // try next field
                    }
                }
            }
        }
        return 0L;
    }

    private Integer firstInt(JsonNode node, String... fields) {
        Long value = firstLong(node, fields);
        if (value == null) {
            return 0;
        }
        return Math.toIntExact(value);
    }

    private String textAtPath(JsonNode node, String path) {
        JsonNode value = valueAtPath(node, path);
        if (value == null || value.isMissingNode() || value.isNull()) {
            return null;
        }
        if (value.isArray()) {
            List<String> values = new ArrayList<>();
            for (JsonNode item : value) {
                String text = nodeToText(item);
                if (text != null && !text.isBlank() && !"null".equalsIgnoreCase(text)) {
                    values.add(text);
                }
            }
            return String.join(",", values);
        }
        String text = nodeToText(value);
        if ("null".equalsIgnoreCase(text)) {
            return null;
        }
        return text;
    }

    private String nodeToText(JsonNode value) {
        if (value == null || value.isMissingNode() || value.isNull()) {
            return null;
        }
        try {
            String text = value.stringValue();
            if (text != null) {
                return text;
            }
        } catch (Exception ignored) {
            // Non-string JSON scalars are converted via toString below.
        }
        return value.toString();
    }

    private JsonNode valueAtPath(JsonNode node, String path) {
        JsonNode current = node;
        for (String segment : path.split("\\.")) {
            if (current == null || current.isMissingNode() || current.isNull()) {
                return null;
            }
            if (current.isArray()) {
                JsonNode first = null;
                for (JsonNode item : current) {
                    first = item;
                    break;
                }
                current = first;
            }
            current = current == null ? null : current.path(segment);
        }
        return current;
    }

    private LocalDateTime parseDateTime(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        for (DateTimeFormatter formatter : DATE_TIME_FORMATTERS) {
            try {
                if (formatter == DATE_TIME_FORMATTERS[2]) {
                    return LocalDate.parse(text, formatter).atStartOfDay();
                }
                return LocalDateTime.parse(text, formatter);
            } catch (Exception ignored) {
                // try next pattern
            }
        }
        return null;
    }
}
