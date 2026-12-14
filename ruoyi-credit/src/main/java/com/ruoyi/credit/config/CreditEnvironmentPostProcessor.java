package com.ruoyi.credit.config;

import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import java.util.Map;

/**
 * 在**自动配置决策之前**排除 Spring AI 的 OpenAI 自动配置。
 *
 * <p>为什么不用 {@code @PropertySource}：模块的 {@code application-credit.yml} 由
 * {@link CreditPropertySourceConfiguration} 加载，时机晚于 {@code @EnableAutoConfiguration}
 * 读取 {@code spring.autoconfigure.exclude}，因此排除不生效、启动会因缺少 apiKey 失败。
 *
 * <p>{@code EnvironmentPostProcessor} 在环境准备阶段执行，早于自动配置，能可靠生效；
 * 同时保持「不改 ruoyi-admin/application.yml」的约束。
 */
public class CreditEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String KEY = "spring.autoconfigure.exclude";

    /** 仅本地规则引擎（app.ai.provider=local）时需要排除的 OpenAI 自动配置。 */
    private static final List<String> EXCLUDES = List.of(
            "org.springframework.ai.model.openai.autoconfigure.OpenAiChatAutoConfiguration",
            "org.springframework.ai.model.openai.autoconfigure.OpenAiEmbeddingAutoConfiguration",
            "org.springframework.ai.model.openai.autoconfigure.OpenAiImageAutoConfiguration",
            "org.springframework.ai.model.openai.autoconfigure.OpenAiAudioSpeechAutoConfiguration",
            "org.springframework.ai.model.openai.autoconfigure.OpenAiAudioTranscriptionAutoConfiguration",
            "org.springframework.ai.model.openai.autoconfigure.OpenAiModerationAutoConfiguration");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        var merged = new LinkedHashSet<String>();
        String existing = environment.getProperty(KEY);
        if (existing != null && !existing.isBlank()) {
            for (String item : existing.split(",")) {
                if (!item.isBlank()) {
                    merged.add(item.trim());
                }
            }
        }
        merged.addAll(EXCLUDES);
        // 放最后：已有显式配置优先，但仍能补上模块需要的排除项
        environment.getPropertySources().addLast(
                new MapPropertySource("creditAutoConfigExcludes", Map.of(KEY, String.join(",", merged))));
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
