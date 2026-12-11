package com.ruoyi.kechuang.config;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import javax.sql.DataSource;
import org.apache.ibatis.session.LocalCacheScope;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * 科创中枢独立的 MyBatis-Plus 配置。
 *
 * <p>与若依原有的 {@code MyBatisConfig} / {@code @MapperScan("com.ruoyi.**.mapper")} 完全隔离：
 * 科创模块的所有 Mapper 均位于 {@code com.ruoyi.kechuang.dao}，使用独立的
 * {@code kechuangSqlSessionFactory}，共享若依主数据源与事务管理器，无需改动若依任何原有代码。
 */
@Configuration(proxyBeanMethods = false)
@MapperScan(
        basePackages = "com.ruoyi.kechuang.dao",
        sqlSessionFactoryRef = "kechuangSqlSessionFactory")
public class KechuangMybatisPlusConfiguration {

    @Bean("kechuangMybatisPlusInterceptor")
    public MybatisPlusInterceptor kechuangMybatisPlusInterceptor() {
        var interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new BoundedPaginationInnerInterceptor());
        return interceptor;
    }

    @Bean("kechuangSqlSessionFactory")
    public SqlSessionFactory kechuangSqlSessionFactory(
            DataSource dataSource,
            @Qualifier("kechuangMybatisPlusInterceptor") MybatisPlusInterceptor interceptor)
            throws Exception {
        var factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setMapperLocations(
                new PathMatchingResourcePatternResolver()
                        .getResources("classpath*:kechuang-mapper/**/*.xml"));
        factory.setPlugins(interceptor);

        var configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setCallSettersOnNulls(true);
        configuration.setLocalCacheScope(LocalCacheScope.STATEMENT);
        configuration.setArgNameBasedConstructorAutoMapping(true);
        factory.setConfiguration(configuration);

        return factory.getObject();
    }
}
