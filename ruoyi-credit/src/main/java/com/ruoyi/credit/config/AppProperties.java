package com.ruoyi.credit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private InitAdmin initAdmin = new InitAdmin();
    private Login login = new Login();
    private ImportSettings importSettings = new ImportSettings();
    private Storage storage = new Storage();
    private Ai ai = new Ai();

    public Storage getStorage() {
        return storage;
    }

    public void setStorage(Storage storage) {
        this.storage = storage;
    }

    public Ai getAi() {
        return ai;
    }

    public void setAi(Ai ai) {
        this.ai = ai;
    }

    public InitAdmin getInitAdmin() {
        return initAdmin;
    }

    public void setInitAdmin(InitAdmin initAdmin) {
        this.initAdmin = initAdmin;
    }

    public Login getLogin() {
        return login;
    }

    public void setLogin(Login login) {
        this.login = login;
    }

    public ImportSettings getImportSettings() {
        return importSettings;
    }

    public void setImportSettings(ImportSettings importSettings) {
        this.importSettings = importSettings;
    }

    public static class InitAdmin {
        /** 是否允许模块自建超管。统一平台模式必须为 false，否则会用配置密码覆盖若依 admin。 */
        private boolean enabled = false;
        private String account = "admin";
        private String password;
        private String name = "系统管理员";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getAccount() {
            return account;
        }

        public void setAccount(String account) {
            this.account = account;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    /**
     * 批量导入策略（TASK-002 备注：学生初始密码策略由部署配置决定）。
     * 键为 {@code app.import-settings.*}（import 为 Java 关键字，故属性名加 Settings 后缀）。
     */
    public static class ImportSettings {

        /** 初始密码规则：LAST6 = 账号（学号/工号）后 6 位；其余值按字面量作为统一初始密码 */
        private String initialPassword = "LAST6";

        public String getInitialPassword() {
            return initialPassword;
        }

        public void setInitialPassword(String initialPassword) {
            this.initialPassword = initialPassword;
        }

        /** 按部署配置推导账号的初始密码；导入账号一律置为首次登录须改密。 */
        public String resolveInitialPassword(String account) {
            if (initialPassword == null || "LAST6".equalsIgnoreCase(initialPassword.trim())) {
                return account.length() <= 6 ? account : account.substring(account.length() - 6);
            }
            return initialPassword;
        }
    }

    /**
     * 材料附件存储（spec/01-architecture.md 决策 7）。键为 {@code app.storage.*}。
     */
    public static class Storage {

        /** 存储实现：local（开发降级） / cos（生产，腾讯云对象存储） */
        private String provider = "local";

        /** 本地存储根目录；相对路径按后端启动目录解析 */
        private String localRoot = "data/uploads";

        /** 附件对外访问前缀，须与静态资源映射一致 */
        private String publicBase = "/files";

        /** 直传凭证签名密钥；留空则每次启动随机生成（仅适用于开发） */
        private String secret;

        /** 单文件大小上限（字节），对齐 spec/01-architecture.md §7 的 20MB */
        private long maxFileSize = 20L * 1024 * 1024;

        /** 直传凭证有效期（秒） */
        private long uploadTokenTtlSeconds = 600;

        /** 腾讯云 COS 凭据与定位，仅 {@code provider=cos} 时读取 */
        private Cos cos = new Cos();

        public Cos getCos() {
            return cos;
        }

        public void setCos(Cos cos) {
            this.cos = cos;
        }

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public String getLocalRoot() {
            return localRoot;
        }

        public void setLocalRoot(String localRoot) {
            this.localRoot = localRoot;
        }

        public String getPublicBase() {
            return publicBase;
        }

        public void setPublicBase(String publicBase) {
            this.publicBase = publicBase;
        }

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getMaxFileSize() {
            return maxFileSize;
        }

        public void setMaxFileSize(long maxFileSize) {
            this.maxFileSize = maxFileSize;
        }

        public long getUploadTokenTtlSeconds() {
            return uploadTokenTtlSeconds;
        }

        public void setUploadTokenTtlSeconds(long uploadTokenTtlSeconds) {
            this.uploadTokenTtlSeconds = uploadTokenTtlSeconds;
        }

        /**
         * 腾讯云 COS（spec/01-architecture.md 决策 7）。键为 {@code app.storage.cos.*}。
         *
         * <p>存放口径为<b>公有读私有写</b>：附件 URL 可直接访问（学生材料不含敏感凭据，
         * 且 UUID 文件名不可枚举），写入只能经后端签发的预签名 PUT —— 前端拿不到长期密钥。
         */
        public static class Cos {

            /** 访问密钥；生产走环境变量，禁止入库 */
            private String secretId;

            private String secretKey;

            /** 地域，如 ap-beijing */
            private String region;

            /** 存储桶全称，含 APPID 后缀，如 wfit-stusys-1330648838 */
            private String bucket;

            /**
             * 附件对外访问根地址；留空则按
             * {@code https://{bucket}.cos.{region}.myqcloud.com} 推导。
             * 绑定 CDN / 自定义域名后填这里，{@code owns()} 与落库地址随之切换。
             */
            private String publicBaseUrl;

            public String getSecretId() {
                return secretId;
            }

            public void setSecretId(String secretId) {
                this.secretId = secretId;
            }

            public String getSecretKey() {
                return secretKey;
            }

            public void setSecretKey(String secretKey) {
                this.secretKey = secretKey;
            }

            public String getRegion() {
                return region;
            }

            public void setRegion(String region) {
                this.region = region;
            }

            public String getBucket() {
                return bucket;
            }

            public void setBucket(String bucket) {
                this.bucket = bucket;
            }

            public String getPublicBaseUrl() {
                return publicBaseUrl;
            }

            public void setPublicBaseUrl(String publicBaseUrl) {
                this.publicBaseUrl = publicBaseUrl;
            }
        }
    }

    /**
     * AI 审核流水线的可插拔实现（spec/01-architecture.md 决策 10）。键为 {@code app.ai.*}。
     *
     * <p>三档 provider 的语义：
     * <ul>
     *   <li>{@code none} —— 未配置任何凭据时的严格降级：材料一律无法识别，全部判定
     *       {@code SYSTEM_ERROR} 并转人工，与 SPEC 5.8.3 一致。</li>
     *   <li>{@code local} —— 开发默认。③ 规则校验真实执行（确定性，不依赖 OCR）；
     *       ④ 模糊判定降级为启发式规则。能从真实数据产出 NORMAL / ANOMALY，
     *       使两条分支与其 UI 在无凭据环境下也可核验。</li>
     *   <li>{@code tencent} —— 生产实现位（腾讯云 OCR + 大模型）。凭据就绪后接入，
     *       替换实现类即可，流水线、落库与状态机不变。</li>
     * </ul>
     */
    public static class Ai {

        /** AI 实现：none / local / tencent */
        private String provider = "local";

        /** 证书编号格式：不符合即计为「编号不合规」（SPEC 5.8.2 #6） */
        private String certificateNoPattern = "^[A-Za-z0-9\\-·—()（）]{4,64}$";

        /** 同一学期内、同一竞赛类型下允许的申报条数上限，超出计为「疑似重复申报」 */
        private int sameTypeLimit = 3;

        /** ① OCR（腾讯云文字识别），仅 {@code provider=tencent} 时读取 */
        private Ocr ocr = new Ocr();

        /** ②④ 大模型（Spring AI → Mimo 的 OpenAI 兼容端点），仅 {@code provider=tencent} 时读取 */
        private Llm llm = new Llm();

        public Ocr getOcr() {
            return ocr;
        }

        public void setOcr(Ocr ocr) {
            this.ocr = ocr;
        }

        public Llm getLlm() {
            return llm;
        }

        public void setLlm(Llm llm) {
            this.llm = llm;
        }

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public String getCertificateNoPattern() {
            return certificateNoPattern;
        }

        public void setCertificateNoPattern(String certificateNoPattern) {
            this.certificateNoPattern = certificateNoPattern;
        }

        public int getSameTypeLimit() {
            return sameTypeLimit;
        }

        public void setSameTypeLimit(int sameTypeLimit) {
            this.sameTypeLimit = sameTypeLimit;
        }

        /**
         * ① OCR 的实现参数。键为 {@code app.ai.ocr.*}。
         *
         * <p>与 COS 共用一套腾讯云密钥，但**「文字识别」要在控制台单独开通**：密钥能签出请求不代表
         * 服务已开通，未开通时调用返回 {@code AuthFailure.ServiceNotActivated} —— 那会被归类为
         * SYSTEM_ERROR 转人工，而不会静默放行（SPEC 5.8.3）。
         */
        public static class Ocr {

            private String secretId;

            private String secretKey;

            /** 地域，如 ap-beijing */
            private String region = "ap-beijing";

            /**
             * 扫描件 PDF 本地渲染后逐页 OCR 的最大页数。
             * 限制是为了防一份几百页的 PDF 把 AI 流水线拖死 —— 超出部分不识别，
             * 由 ④ 以「材料不完整」归入 ANOMALY，而不是让整条流水线超时。
             */
            private int maxPdfPages = 5;

            /** 渲染扫描件的 DPI；太低会显著降低 OCR 准确率，太高会让请求体超限 */
            private int renderDpi = 150;

            public String getSecretId() {
                return secretId;
            }

            public void setSecretId(String secretId) {
                this.secretId = secretId;
            }

            public String getSecretKey() {
                return secretKey;
            }

            public void setSecretKey(String secretKey) {
                this.secretKey = secretKey;
            }

            public String getRegion() {
                return region;
            }

            public void setRegion(String region) {
                this.region = region;
            }

            public int getMaxPdfPages() {
                return maxPdfPages;
            }

            public void setMaxPdfPages(int maxPdfPages) {
                this.maxPdfPages = maxPdfPages;
            }

            public int getRenderDpi() {
                return renderDpi;
            }

            public void setRenderDpi(int renderDpi) {
                this.renderDpi = renderDpi;
            }
        }

        /**
         * ②④ 大模型的实现参数。键为 {@code app.ai.llm.*}。
         *
         * <p>走 OpenAI 兼容协议（Spring AI 的 {@code OpenAI Chat}），故任何兼容端点都能换进来，
         * 端点和模型分别由 {@code base-url} 与 {@code model} 配置。审核流程发送 OCR 文本和审核字段。
         */
        public static class Llm {

            private String apiKey;

            /**
             * OpenAI 兼容根地址，<b>按厂商文档原样填、含版本段</b>，如 {@code https://.../v1}。
             * 代码在其后追加 {@code /chat/completions}（见 {@code OpenAiConfig}），
             * 故此处不要再带 {@code /chat/completions} 之类的具体路径。
             */
            private String baseUrl = "https://api.xiaomimimo.com/v1";

            private String model = "mimo-v2.6-pro";

            /** 单次调用超时（秒）。模型不可用时须尽快落到 SYSTEM_ERROR，不能把审核队列卡住 */
            private int timeoutSeconds = 60;

            /** 温度：结构化提取与判定都要求稳定复现，取 0 */
            private double temperature = 0.0;

            public String getApiKey() {
                return apiKey;
            }

            public void setApiKey(String apiKey) {
                this.apiKey = apiKey;
            }

            public String getBaseUrl() {
                return baseUrl;
            }

            public void setBaseUrl(String baseUrl) {
                this.baseUrl = baseUrl;
            }

            public String getModel() {
                return model;
            }

            public void setModel(String model) {
                this.model = model;
            }

            public int getTimeoutSeconds() {
                return timeoutSeconds;
            }

            public void setTimeoutSeconds(int timeoutSeconds) {
                this.timeoutSeconds = timeoutSeconds;
            }

            public double getTemperature() {
                return temperature;
            }

            public void setTemperature(double temperature) {
                this.temperature = temperature;
            }
        }
    }

    public static class Login {
        /** 触发锁定前允许的连续失败次数 */
        private int maxFail = 5;
        /** 锁定时长（分钟） */
        private int lockMinutes = 15;

        public int getMaxFail() {
            return maxFail;
        }

        public void setMaxFail(int maxFail) {
            this.maxFail = maxFail;
        }

        public int getLockMinutes() {
            return lockMinutes;
        }

        public void setLockMinutes(int lockMinutes) {
            this.lockMinutes = lockMinutes;
        }
    }
}
