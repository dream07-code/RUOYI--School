package com.ruoyi.credit.config;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * 大模型手工装配（spec/01-architecture.md 决策 10）。
 *
 * <p><b>为什么不用自动配置：</b>{@code spring-ai-starter-model-openai} 的自动配置只要在
 * classpath 上就会按 {@code spring.ai.openai.*} 建 ChatModel，而 {@code provider=local/none}
 * 时根本没有 api-key —— 启动即失败。故 {@code spring.autoconfigure.exclude} 里排掉那六个
 * 自动配置类，改由本类按 {@code app.ai.provider=tencent} 装配，与 OCR / LLM 两档实现位的
 * 装配条件一致。
 *
 * <p>走 OpenAI 兼容协议，故任何兼容端点（当前是 Mimo）都能只改配置换进来。
 */
@Configuration
@ConditionalOnProperty(prefix = "app.ai", name = "provider", havingValue = "tencent")
public class OpenAiConfig {

    @Bean
    public ChatModel chatModel(AppProperties properties) {
        AppProperties.Ai.Llm llm = properties.getAi().getLlm();
        String apiKey = require(llm.getApiKey(), "app.ai.llm.api-key");
        String baseUrl = require(llm.getBaseUrl(), "app.ai.llm.base-url");

        // 连接与读取超时必须显式设置：默认无限等待，模型侧卡住会把审核队列一起卡住
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(10));
        requestFactory.setReadTimeout(Duration.ofSeconds(llm.getTimeoutSeconds()));

        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                // Spring AI 的默认路径是 /v1/chat/completions（base-url 不含版本段）。本项目的
                // app.ai.llm.base-url 按厂商文档原样填版本段（如 https://.../v1），故这里把路径
                // 收敛成 /chat/completions —— 否则拼出 /v1/v1/chat/completions，端点返回 404。
                .completionsPath("/chat/completions")
                .restClientBuilder(RestClient.builder().requestFactory(requestFactory))
                .build();

        return OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(OpenAiChatOptions.builder()
                        .model(llm.getModel())
                        .temperature(llm.getTemperature())
                        .build())
                .build();
    }

    private static String require(String value, String key) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("app.ai.provider=tencent 但 " + key
                    + " 未配置；配置项见 deploy/scripts/backend.env.example");
        }
        return value.trim();
    }
}
