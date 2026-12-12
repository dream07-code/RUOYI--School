package com.ruoyi.framework.config;

import com.ruoyi.common.core.redis.CacheStore;
import com.ruoyi.common.core.redis.InMemoryCacheStore;
import com.ruoyi.common.core.redis.RedisCacheStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 缓存与密码编码器装配：
 * - app.session.store=memory（默认）：纯内存缓存，开发机无需启动 Redis
 * - app.session.store=redis：Redis 缓存，支持重启不掉线与多实例
 */
@Configuration
public class CacheStoreConfig {

    private static final Logger log = LoggerFactory.getLogger(CacheStoreConfig.class);

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CacheStore cacheStore(@Value("${app.session.store:memory}") String storeMode,
                                 ObjectProvider<RedisTemplate<Object, Object>> redisTemplateProvider) {
        if ("redis".equalsIgnoreCase(storeMode)) {
            RedisTemplate<Object, Object> template = redisTemplateProvider.getIfAvailable();
            if (template == null) {
                throw new IllegalStateException("app.session.store=redis 但未装配 RedisTemplate");
            }
            log.info("若依会话存储已启用 Redis 模式");
            return new RedisCacheStore(template);
        }
        log.info("若依会话存储已启用内存降级模式（app.session.store=memory）");
        return new InMemoryCacheStore();
    }
}
