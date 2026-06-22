package com.qzh.adx.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * ADX配置类，用于绑定和存储ADX相关的配置属性
 * 使用@ConfigurationProperties注解将配置文件中以"adx"为前缀的属性绑定到该类
 */
@Data
@Component
@ConfigurationProperties(prefix = "adx")
public class AdxProperties {

    /**
     * 爬虫相关配置
     */
    private final Crawler crawler = new Crawler();
    /**
     * 认证相关配置
     */
    private final Auth auth = new Auth();
    /**
     * 定时任务相关配置
     */
    private final Schedule schedule = new Schedule();
    /**
     * 限制相关配置
     */
    private final Limits limits = new Limits();
    /**
     * 排行榜抓取相关配置
     */
    private final RankingCapture rankingCapture = new RankingCapture();
    /**
     * NiKa 网关调用配置
     */
    private final Nika nika = new Nika();

    /**
     * 爬虫配置类
     */
    @Data
    public static class Crawler {
        /**
         * 基础URL
         */
        @NotBlank
        private String baseUrl;
        /**
         * 连接超时时间（毫秒）
         */
        @Min(100)
        private int connectTimeoutMs = 5000;
        /**
         * 读取超时时间（毫秒）
         */
        @Min(100)
        private int readTimeoutMs = 10000;
        /**
         * 用户代理字符串
         */
        @NotBlank
        private String userAgent;
        /**
         * Cookie值
         */
        private String cookie = "";
        /**
         * HTTP请求引用地址
         */
        private String referer = "https://adxray-app.dataeye.com/creative/material";
        /**
         * 搜索素材API路径
         */
        private String searchMaterialPath = "/api/app/material/searchMaterial";
        /**
         * 短剧热榜列表API路径
         */
        private String playletHotRankingPath = "/api/app/playlet/listHotRanking";
        /**
         * 额外的HTTP请求头
         */
        private Map<String, String> extraHeaders = new HashMap<>();
        /**
         * 素材搜索参数
         */
        private Map<String, String> materialSearchParams = new HashMap<>();
        /**
         * 短剧热榜参数
         */
        private Map<String, String> playletHotRankingParams = new HashMap<>();
        /**
         * 短剧素材搜索参数
         */
        private Map<String, String> playletMaterialSearchParams = new HashMap<>();
        /**
         * ranking 抓取时按 playletId 查素材参数（全周期高曝光）
         */
        private Map<String, String> rankingMaterialSearchParams = new HashMap<>();
        /**
         * searchMaterial 剧名检索字段名（浏览器 Payload 为 searchKey）
         */
        private String playletNameParam = "searchKey";
        /**
         * 人工延迟配置
         */
        private final HumanDelay humanDelay = new HumanDelay();

        /**
         * 人工延迟配置类
         */
        @Data
        public static class HumanDelay {
            /**
             * 是否启用人工延迟
             */
            private boolean enabled = true;
            /**
             * 最小延迟时间（毫秒）
             */
            @Min(0)
            private int minMs = 800;
            /**
             * 最大延迟时间（毫秒）
             */
            @Min(0)
            private int maxMs = 2500;
            /**
             * 翻第 2 页及之后时可单独配置更长的间隔
             */
            @Min(0)
            private int pageMinMs = 1500;
            @Min(0)
            private int pageMaxMs = 4000;
            /**
             * 按剧名搜索 ADX 时的间隔（模拟输入剧名后搜索）
             */
            @Min(0)
            private int playletMinMs = 1500;
            @Min(0)
            private int playletMaxMs = 4500;
        }
    }

    /**
     * 认证配置类
     */
    @Data
    public static class Auth {
        /**
         * 是否启用认证
         */
        private boolean enabled = true;
        /**
         * 账户ID
         */
        private String accountId = "";
        /**
         * 密码
         */
        private String password = "";
        /**
         * 验证码保存路径
         */
        private String captchaSavePath = "data/adx-captcha.png";
        /**
         * 登录页面引用地址
         */
        private String loginReferer = "https://adxray-app.dataeye.com/";
        /**
         * 会话存活时间（分钟）
         */
        private long sessionTtlMinutes = 480;
        /**
         * 验证码OCR配置
         */
        private final CaptchaOcr captchaOcr = new CaptchaOcr();

        /**
         * 验证码OCR配置类
         */
        @Data
        public static class CaptchaOcr {
            /**
             * 是否启用验证码OCR
             */
            private boolean enabled = false;
            /**
             * OCR服务URL
             */
            private String url = "";
            /**
             * 图片参数名称
             */
            private String imageParamName = "imageBase64";
            /**
             * OCR结果保存路径
             */
            private String resultPath = "data.text";
            /**
             * 最大尝试次数
             */
            @Min(1)
            private int maxAttempts = 3;
            /**
             * OCR请求头
             */
            private Map<String, String> headers = new HashMap<>();
        }
    }

    /**
     * 定时任务配置类
     */
    @Data
    public static class Schedule {
        /**
         * 日榜抓取 cron（每小时）
         */
        @NotBlank
        private String dailyCron = "0 0 10-17 * * ?";
        /**
         * 时速榜抓取 cron（在日榜后半小时执行）
         */
        @NotBlank
        private String rankingCron = "0 30 10-17 * * ?";
        /**
         * 是否启用随机抖动
         */
        private boolean jitterEnabled = true;
        /**
         * 最大随机抖动时间（秒）
         */
        @Min(0)
        private int jitterMaxSeconds = 300;
    }

    /**
     * 限制配置类
     */
    @Data
    public static class Limits {
        /**
         * 每日Top N数量
         */
        @Min(1)
        private int dailyTopN = 200;
        /**
         * 每批抓取短剧数量
         */
        @Min(1)
        private int playletBatchSize = 10;
        /**
         * 批内并行抓取短剧线程数
         */
        @Min(1)
        private int playletParallelism = 4;
    }

    /**
     * 排行榜抓取配置类
     */
    @Data
    public static class RankingCapture {
        /**
         * 单次任务最多处理的排行榜记录数
         */
        @Min(1)
        private int batchSize = 100;
        /**
         * 可选：只处理指定榜单分类（1=时速榜，2=热力榜）
         */
        private Integer rankingCategory;
        /**
         * 按剧名搜索 ADX 时每页条数（取曝光最高 1 条）
         */
        @Min(1)
        private int searchPageSize = 40;
        /**
         * 是否要求 ADX 返回素材剧名与 searchKey 匹配
         */
        private boolean requireNameMatch = true;
        /**
         * 是否重试上次 NO_RESULT 状态
         */
        private boolean retryNoResult = true;
        /**
         * 是否重试上次 FAILED 状态
         */
        private boolean retryFailed = true;
        /**
         * 是否启用随机抖动
         */
        private boolean jitterEnabled = true;
        /**
         * 最大随机抖动时间（秒）
         */
        @Min(0)
        private int jitterMaxSeconds = 180;
        /**
         * listHotRanking 查询日偏移：1 表示查前一天
         */
        @Min(0)
        private int hotRankingDayOffset = 1;
        /**
         * ranking 素材全周期窗口天数（含结束日）
         */
        @Min(1)
        private int materialCycleDays = 3;
    }

    /**
     * NiKa 调用配置
     */
    @Data
    public static class Nika {
        /**
         * 是否启用抓取后自动触发 NiKa 短链转长链
         */
        private boolean enabled = true;
        /**
         * true=走网关（需配置白名单）；false=直连 nika-basic（无需 token）
         */
        private boolean useGateway = false;
        /**
         * 直连 nika-basic 地址，例如 http://192.168.2.86:58105
         */
        @NotBlank
        private String directBaseUrl = "http://192.168.2.86:58105";
        /**
         * 直连路径（服务内路径）
         */
        @NotBlank
        private String directFetchMaterialPath = "/adx/tos/fetch/material";
        /**
         * 网关入口，例如 http://nika.xingvision.cn/prod-api
         */
        @NotBlank
        private String gatewayBaseUrl = "http://test.nika.xingvision.cn/prod-api";
        /**
         * 网关路径（带 /basic 前缀）
         */
        @NotBlank
        private String gatewayFetchMaterialPath = "/basic/adx/tos/fetch/material";
        @Min(100)
        private int connectTimeoutMs = 10_000;
        /**
         * 全表批处理读超时（毫秒）
         */
        @Min(1000)
        private int readTimeoutMs = 7_200_000;
        /**
         * 按剧 scoped 转链读超时（毫秒）
         */
        @Min(1000)
        private int scopedReadTimeoutMs = 600_000;
    }

}
