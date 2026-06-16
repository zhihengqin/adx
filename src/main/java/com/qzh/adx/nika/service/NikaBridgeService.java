package com.qzh.adx.nika.service;

import com.qzh.adx.nika.domain.dto.NikaHighlightSubmitRequest;
import com.qzh.adx.nika.domain.dto.NikaSocketMessageRequest;
import tools.jackson.databind.JsonNode;

public interface NikaBridgeService {

    JsonNode submitMediaKit(NikaHighlightSubmitRequest request);

    JsonNode pollMediaKit();

    JsonNode sendSocketMessage(NikaSocketMessageRequest request);
}
