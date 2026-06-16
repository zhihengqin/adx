package com.qzh.adx.material.service.impl;

import com.qzh.adx.material.domain.dto.CaptureReportResponse;
import com.qzh.adx.material.domain.dto.DramaMaterialSummaryDto;
import com.qzh.adx.material.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class NotificationServiceImpl implements NotificationService {

    @Override
    public void notifyCaptureResult(CaptureReportResponse response) {
        StringBuilder messageBuilder = new StringBuilder();
        messageBuilder.append("抓取批次: ").append(response.getBatchNo())
                .append(", 总抓取: ").append(response.getTotalFetched())
                .append(", 新增: ").append(response.getNewFetched())
                .append(", 去重过滤: ").append(response.getDuplicateFiltered());

        for (DramaMaterialSummaryDto item : response.getItems()) {
            messageBuilder.append(System.lineSeparator())
                    .append("剧名=").append(item.getDramaName())
                    .append(", 类型=").append(item.getDramaType())
                    .append(", 上线时间=").append(item.getOnlineTime())
                    .append(", 版权方=").append(item.getCopyrightOwner())
                    .append(", 素材数=").append(item.getMaterialCount());
        }
        // 这里预留机器人推送对接点，默认打印日志。
        log.info("Capture report notification: {}", messageBuilder);
    }
}
