package com.qzh.adx.nika.service.impl;

import com.qzh.adx.nika.client.NikaApiClient;
import com.qzh.adx.nika.domain.dto.NikaHighlightSubmitRequest;
import com.qzh.adx.nika.domain.dto.NikaSocketMessageRequest;
import com.qzh.adx.nika.service.NikaBridgeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

@Service
@RequiredArgsConstructor
public class NikaBridgeServiceImpl implements NikaBridgeService {

    private final NikaApiClient nikaApiClient;

    @Override
    public JsonNode submitMediaKit(NikaHighlightSubmitRequest request) {
        return nikaApiClient.submitMediaKit(request);
    }

    @Override
    public JsonNode pollMediaKit() {
        return nikaApiClient.pollMediaKit();
    }

    @Override
    public JsonNode sendSocketMessage(NikaSocketMessageRequest request) {
        return nikaApiClient.sendSocketMessage(request);
    }
}
