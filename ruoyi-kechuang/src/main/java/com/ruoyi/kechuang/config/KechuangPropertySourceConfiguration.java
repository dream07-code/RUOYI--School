package com.ruoyi.kechuang.config;

import java.io.IOException;
import java.util.Properties;
import com.ruoyi.kechuang.config.properties.PointsPolicyProperties;
import com.ruoyi.kechuang.config.properties.RateLimitProperties;
import com.ruoyi.kechuang.config.properties.ReportProperties;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.PropertiesPropertySource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.core.io.support.PropertySourceFactory;

/**
 * 加载科创模块默认配置 {@code classpath:application-kechuang.yml}。
 *
 * <p>通过模块内部 {@code @PropertySource} 挂载，无需修改 {@code ruoyi-admin/application.yml}；
 * 主应用中的同名配置或环境变量具有更高优先级，可直接覆盖这里的默认值。
 *
 * <p>{@code @EnableConfigurationProperties} 注册本模块中仅标注了 {@code @ConfigurationProperties}、
 * 却被 Service/Worker 直接注入的属性类（此前遗漏注册会导致启动时 "No qualifying bean of type ..."）。
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({
    PointsPolicyProperties.class,
    ReportProperties.class,
    RateLimitProperties.class
})
@PropertySource(
        value = "classpath:application-kechuang.yml",
        factory = KechuangPropertySourceConfiguration.YamlPropertySourceFactory.class)
public class KechuangPropertySourceConfiguration {

    public static class YamlPropertySourceFactory implements PropertySourceFactory {
        @Override
        public org.springframework.core.env.PropertySource<?> createPropertySource(
                String name, EncodedResource encodedResource) throws IOException {
            var factory = new YamlPropertiesFactoryBean();
            factory.setResources(encodedResource.getResource());
            Properties properties = factory.getObject();
            String sourceName = name != null ? name : encodedResource.getResource().getFilename();
            return new PropertiesPropertySource(
                    sourceName != null ? sourceName : "application-kechuang.yml",
                    properties != null ? properties : new Properties());
        }
    }
}
