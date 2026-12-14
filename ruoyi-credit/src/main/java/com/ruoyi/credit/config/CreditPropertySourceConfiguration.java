package com.ruoyi.credit.config;

import java.io.IOException;
import java.util.Properties;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.PropertiesPropertySource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.core.io.support.PropertySourceFactory;

/**
 * 加载学分模块默认配置 {@code classpath:application-credit.yml}。
 *
 * <p>与 {@code ruoyi-kechuang} 同一做法：模块内 {@code @PropertySource} + 自定义 YAML 工厂，
 * 不修改 {@code ruoyi-admin/application.yml}；主应用同名配置与环境变量优先级更高。
 *
 * <p>注：{@code AppProperties} 本身已用 {@code @Component + @ConfigurationProperties} 注册，
 * 这里不再 {@code @EnableConfigurationProperties}，否则会出现两个同类型 Bean。
 */
@Configuration(proxyBeanMethods = false)
@PropertySource(
        value = "classpath:application-credit.yml",
        factory = CreditPropertySourceConfiguration.YamlPropertySourceFactory.class)
public class CreditPropertySourceConfiguration {

    public static class YamlPropertySourceFactory implements PropertySourceFactory {
        @Override
        public org.springframework.core.env.PropertySource<?> createPropertySource(
                String name, EncodedResource encodedResource) throws IOException {
            var factory = new YamlPropertiesFactoryBean();
            factory.setResources(encodedResource.getResource());
            Properties properties = factory.getObject();
            String sourceName = name != null ? name : encodedResource.getResource().getFilename();
            return new PropertiesPropertySource(
                    sourceName != null ? sourceName : "application-credit.yml",
                    properties != null ? properties : new Properties());
        }
    }
}
