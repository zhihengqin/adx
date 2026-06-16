package com.qzh.adx.material.client;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdxRaySignUtilTest {

    @Test
    void shouldMatchBrowserSignSample() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("0", "0");
        params.put("1", "2");
        params.put("sortBy", "EXPOSURE_NUM");
        params.put("startDate", "2026-06-12");
        params.put("endDate", "2026-06-12");
        params.put("industry", "02");
        params.put("onlyShowNew", "true");
        params.put("pageId", "1");
        params.put("pageSize", "40");
        params.put("isSimilar", "0");
        params.put("pageName", "MATERIAL");
        params.put("thisTimes", "1781243745281");

        String sign = AdxRaySignUtil.computeSign(params);
        assertEquals("D5218FAB7B874D2F880EEC3C319F9A5B", sign);
    }
}
