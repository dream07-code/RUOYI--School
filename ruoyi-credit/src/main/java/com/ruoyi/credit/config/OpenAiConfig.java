package com.ruoyi.credit.config;

import com.openai.client.OpenAIClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.setup.OpenAiSetup;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * 大模型手工装配（Spring AI 2.0.2 / OpenAI Java SDK 适配）。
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

        OpenAIClient client = OpenAiSetup.setupSyncClient(
                baseUrl,
                apiKey,
                null,
                null,
                null,
                null,
                false,
                false,
                llm.getModel(),
                Duration.ofSeconds(llm.getTimeoutSeconds()),
                2,
                null,
                Map.of(),
                null,
                null,
                List.of()
        );

        return OpenAiChatModel.builder()
                .openAiClient(client)
                .options(OpenAiChatOptions.builder()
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
