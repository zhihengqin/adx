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
     * 上传相关配置
     */
    private final Upload upload = new Upload();
    /**
     * 排行榜抓取相关配置
     */
    private final RankingCapture rankingCapture = new RankingCapture();
    /**
     * Nika相关配置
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
         * 搜索行业数量API路径
         */
        private String searchIndustryCountPath = "/api/app/material/searchIndustryCount";
        /**
         * 额外的HTTP请求头
         */
        private Map<String, String> extraHeaders = new HashMap<>();
        /**
         * 素材搜索参数
         */
        private Map<String, String> materialSearchParams = new HashMap<>();
        /**
         * 短剧素材搜索参数
         */
        private Map<String, String> playletMaterialSearchParams = new HashMap<>();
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
         * cron表达式
         */
        @NotBlank
        private String cron = "0 0 * * * ?";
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
    }

    /**
     * 上传配置类
     */
    @Data
    public static class Upload {
        /**
         * 审核账户
         */
        @NotBlank
        private String reviewAccount;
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
    }

    /**
     * Nika配置类
     */
    @Data
    public static class Nika {
        /**
         * 统一网关地址（例如 http://127.0.0.1:8080）。
         * 未单独配置 ai/socket/auth base-url 时将回退使用该值。
         */
        private String baseUrl = "";
        private String aiBaseUrl = "";
        private String socketBaseUrl = "";
        private String authBaseUrl = "";
        /**
         * Nika认证配置
         */
        private final Auth auth = new Auth();
        /**
         * Nika AI配置
         */
        private final Ai ai = new Ai();
        /**
         * Nika Socket配置
         */
        private final Socket socket = new Socket();

        /**
         * 获取AI服务的基地址URL
         * 如果aiBaseUrl不为空则返回aiBaseUrl，否则返回baseUrl作为默认值
         *
         * @return 返回AI服务的基地址URL
         */
        public String getAiBaseUrl() {
            return org.springframework.util.StringUtils.hasText(aiBaseUrl) ? aiBaseUrl : baseUrl;
        }

        /**
         * 获取Socket服务的基地址URL
         * 如果socketBaseUrl不为空则返回socketBaseUrl，否则返回baseUrl作为默认值
         *
         * @return 返回Socket服务的基地址URL
         */
        public String getSocketBaseUrl() {
            return org.springframework.util.StringUtils.hasText(socketBaseUrl) ? socketBaseUrl : baseUrl;
        }

        /**
         * 获取认证服务的基地址URL
         * 如果authBaseUrl不为空则返回authBaseUrl，否则返回baseUrl作为默认值
         *
         * @return 返回认证服务的基地址URL
         */
        public String getAuthBaseUrl() {
            return org.springframework.util.StringUtils.hasText(authBaseUrl) ? authBaseUrl : baseUrl;
        }

        @Data
        public static class Auth {
            /**
             * true 时自动调用登录接口获取 token。
             */
            private boolean autoLogin = false;
            private String loginPath = "/auth/login";
            private String username = "";
            private String password = "";
            /**
             * 当 autoLogin=false 时使用静态 token（可写 Bearer 前缀，也可只写 token）。
             */
            private String token = "";
        }

        /**
         * AI类，包含两个私有属性，分别用于存储提交路径和轮询路径
         * 使用@Data注解自动生成getter、setter、toString等方法
         */
        @Data
        public static class Ai {
            // 提交路径，默认值为"/drama/highlight/mediakit/submit"
            private String submitPath = "/drama/highlight/mediakit/submit";
            // 轮询路径，默认值为"/drama/highlight/mediakit/poll"
            private String pollPath = "/drama/highlight/mediakit/poll";
        }

        @Data
        public static class Socket {
            private String sendPath = "/socket/message/send";
            /**
             * true: 使用 from-source=inner；false: 使用 Bearer token 鉴权。
             */
            private boolean useInnerAuth = true;
        }
    }
}
