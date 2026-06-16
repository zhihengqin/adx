package com.qzh.adx.material.client;

import com.qzh.adx.config.AdxProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

/**
 * AdxRayHumanDelay类，用于模拟人类操作时的延迟行为
 * 通过添加随机延迟来避免被识别为自动化操作
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdxRayHumanDelay {

    /**
     * 注入AdxProperties配置类
     */
    private final AdxProperties adxProperties;

    /**
     * 在执行普通操作前添加延迟
     * @param action 操作名称
     */
    public void pauseBeforeAction(String action) {
        pause(resolveDelayMs(DelayKind.NORMAL), action);
    }

    /**
     * 在执行分页操作前添加延迟
     * @param action 操作名称
     * @param pageId 页码，大于1表示分页操作
     */
    public void pauseBeforePagedAction(String action, int pageId) {
        pause(resolveDelayMs(pageId > 1 ? DelayKind.PAGED : DelayKind.NORMAL), action);
    }

    /**
     * 在执行小品搜索操作前添加延迟
     * @param action 操作名称
     */
    public void pauseBeforePlayletSearch(String action) {
        pause(resolveDelayMs(DelayKind.PLAYLET), action);
    }

    /**
     * 在执行计划任务前添加随机抖动延迟
     */
    public void pauseScheduleJitter() {
        pauseTaskJitter(
                adxProperties.getSchedule().isJitterEnabled(),
                adxProperties.getSchedule().getJitterMaxSeconds(),
                "scheduled daily capture");
    }

    /**
     * 在执行排名捕获前添加随机抖动延迟
     */
    public void pauseRankingCaptureJitter() {
        AdxProperties.RankingCapture rankingCapture = adxProperties.getRankingCapture();
        pauseTaskJitter(
                rankingCapture.isJitterEnabled(),
                rankingCapture.getJitterMaxSeconds(),
                "ranking capture");
    }

    /**
     * 根据配置添加任务抖动延迟
     * @param enabled 是否启用抖动
     * @param maxSeconds 最大抖动秒数
     * @param taskName 任务名称
     */
    private void pauseTaskJitter(boolean enabled, int maxSeconds, String taskName) {
        if (!enabled || maxSeconds <= 0) {
            return;
        }
        int seconds = ThreadLocalRandom.current().nextInt(0, maxSeconds + 1);
        if (seconds <= 0) {
            return;
        }
        log.info("Task jitter: waiting {}s before {}", seconds, taskName);
        sleep(seconds * 1000L, taskName + " jitter");
    }

    /**
     * 根据延迟类型解析延迟时间（毫秒）
     * @param kind 延迟类型
     * @return 延迟毫秒数
     */
    private int resolveDelayMs(DelayKind kind) {
        AdxProperties.Crawler.HumanDelay delay = adxProperties.getCrawler().getHumanDelay();
        if (delay == null || !delay.isEnabled()) {
            return 0;
        }
        int minMs;
        int maxMs;
        switch (kind) {
            case PAGED -> {
                minMs = delay.getPageMinMs();
                maxMs = delay.getPageMaxMs();
            }
            case PLAYLET -> {
                minMs = delay.getPlayletMinMs();
                maxMs = delay.getPlayletMaxMs();
            }
            default -> {
                minMs = delay.getMinMs();
                maxMs = delay.getMaxMs();
            }
        }
        if (minMs < 0) {
            minMs = 0;
        }
        if (maxMs < minMs) {
            maxMs = minMs;
        }
        if (maxMs == 0) {
            return 0;
        }
        return ThreadLocalRandom.current().nextInt(minMs, maxMs + 1);
    }

    /**
     * 执行延迟操作
     * @param delayMs 延迟毫秒数
     * @param action 操作名称
     */
    private void pause(int delayMs, String action) {
        if (delayMs <= 0) {
            return;
        }
        log.debug("Human delay {}ms before {}", delayMs, action);
        sleep(delayMs, action);
    }

    /**
     * 线程休眠方法
     * @param delayMs 延迟毫秒数
     * @param action 操作名称
     */
    private void sleep(long delayMs, String action) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Human delay interrupted before " + action, ex);
        }
    }

    /**
     * 延迟类型枚举
     */
    private enum DelayKind {
        NORMAL, PAGED, PLAYLET
    }
}
