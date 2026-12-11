package com.ruoyi.kechuang.config;

import java.io.IOException;
import java.util.Properties;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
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
 */
@Configuration(proxyBeanMethods = false)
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
