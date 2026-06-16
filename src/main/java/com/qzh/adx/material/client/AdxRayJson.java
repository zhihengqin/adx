package com.qzh.adx.material.client;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

final class AdxRayJson {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private AdxRayJson() {
    }

    static JsonNode readTree(String json) {
        try {
            return MAPPER.readTree(json);
        } catch (Exception ex) {
            throw new IllegalStateException("Invalid ADXray JSON response", ex);
        }
    }
}
