package com.qzh.adx.material.client;

/**
 * ADXray HTTP 请求前的拟人化等待策略。
 */
public enum AdxRayRequestPacing {
    /** 不等待，直接请求（用于手动触发加速） */
    NONE,
    /** 普通请求（800–2500ms） */
    NORMAL,
    /** 翻页请求（第 1 页普通，第 2 页起 1500–4000ms） */
    PAGED,
    /** 按剧名搜索（1500–4500ms） */
    PLAYLET
}
