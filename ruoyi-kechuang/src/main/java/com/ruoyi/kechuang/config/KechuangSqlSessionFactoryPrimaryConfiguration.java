package com.ruoyi.kechuang.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 修复若依主 {@code SqlSessionFactory} 与科创 {@code kechuangSqlSessionFactory} 的类型注入歧义。
 *
 * <p>背景：若依 {@code ApplicationConfig} 上的 {@code @MapperScan("com.ruoyi.**.mapper")} 未指定
 * {@code sqlSessionFactoryRef}，mybatis-spring 的 {@code ClassPathMapperScanner} 会按类型自动注入
 * {@code SqlSessionFactory}。一旦容器内存在第二个同类型 Bean（本模块的 {@code kechuangSqlSessionFactory}），
 * 若依所有 Mapper（如 {@code SysConfigMapper}）都会因 “required a single bean, but 2 were found” 启动失败。
 *
 * <p>本配置以纯增量的方式解决：在 BeanDefinition 阶段把若依原有的 {@code sqlSessionFactory} 标记为
 * {@code primary}，使按类型注入稳定回落到若依主工厂。科创模块自身的 Mapper 已在
 * {@link KechuangMybatisPlusConfiguration} 中通过 {@code sqlSessionFactoryRef} 显式绑定，不受影响。
 *
 * <p>该修复不修改 {@code ruoyi-common} / {@code ruoyi-framework} / {@code ruoyi-system} 等任何若依源码，
 * 符合本仓库“零改动若依核心代码”的约束。
 */
@Configuration(proxyBeanMethods = false)
public class KechuangSqlSessionFactoryPrimaryConfiguration {

    /** 若依 {@code MyBatisConfig#sqlSessionFactory} 的 Bean 名称。 */
    private static final String RUOYI_SQL_SESSION_FACTORY = "sqlSessionFactory";

    /**
     * 必须是 {@code static}：BeanFactoryPostProcessor 需在容器早期实例化，
     * 避免提前触发所在 {@code @Configuration} 类的实例化。
     */
    @Bean
    public static BeanFactoryPostProcessor ruoyiSqlSessionFactoryPrimaryMarker() {
        return beanFactory -> {
            if (beanFactory.containsBeanDefinition(RUOYI_SQL_SESSION_FACTORY)) {
                beanFactory.getBeanDefinition(RUOYI_SQL_SESSION_FACTORY).setPrimary(true);
            }
        };
    }
}
