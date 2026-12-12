package com.ruoyi.credit.config;

import com.ruoyi.credit.storage.LocalDiskStorageProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 本地存储降级时把附件目录挂到静态路径（spec/01-architecture.md 决策 7）。
 *
 * <p>映射前缀在 {@code /api/**} 之外，故不经过 Sa-Token 登录拦截——附件地址由不可枚举的
 * UUID 文件名保证不可猜测，与生产环境 COS 的「公有读私有写 + 预签名写入」口径一致。
 */
@Configuration
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalStorageWebConfig implements WebMvcConfigurer {

    private final AppProperties properties;
    private final LocalDiskStorageProvider provider;

    public LocalStorageWebConfig(AppProperties properties, LocalDiskStorageProvider provider) {
        this.properties = properties;
        this.provider = provider;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String base = properties.getStorage().getPublicBase();
        String location = provider.root().toUri().toString();
        registry.addResourceHandler(base + "/**")
                .addResourceLocations(location.endsWith("/") ? location : location + "/");
    }
}
