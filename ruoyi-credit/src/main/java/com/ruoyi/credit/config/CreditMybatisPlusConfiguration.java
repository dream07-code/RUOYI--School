package com.ruoyi.credit.config;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import javax.sql.DataSource;
import org.apache.ibatis.session.LocalCacheScope;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 学分申报模块独立的 MyBatis-Plus 配置（与 {@code ruoyi-kechuang} 同一套隔离方案）。
 *
 * <p>为什么需要：若依底座使用原生 MyBatis，且 {@code ApplicationConfig} 上有
 * {@code @MapperScan("com.ruoyi.**.mapper")}，会把模块的 MyBatis-Plus Mapper 抢到非 MP 工厂，
 * 导致 {@code BaseMapper} 的内置方法不可用。因此本模块的 Mapper 统一放在
 * {@code com.ruoyi.credit.dao}（**不放 {@code mapper} 包**），并在这里用
 * {@code sqlSessionFactoryRef} 显式绑定独立的 {@code creditSqlSessionFactory}。
 *
 * <p>注意：**不要**开启 {@code setArgNameBasedConstructorAutoMapping(true)}。
 * 模块大量使用 record 作为查询投影，参数名（如 {@code group}）与列名（{@code rule_group}）
 * 并不一致，按名映射会抛「Constructor auto-mapping ... were not found」；
 * 上游依赖默认的**按位置**映射，这里保持一致。
 *
 * <p>不修改若依任何源码；若依主工厂的 {@code primary} 标记由
 * {@code KechuangSqlSessionFactoryPrimaryConfiguration} 负责，两者互不影响。
 */
@Configuration(proxyBeanMethods = false)
@MapperScan(
        basePackages = "com.ruoyi.credit.dao",
        sqlSessionFactoryRef = "creditSqlSessionFactory")
public class CreditMybatisPlusConfiguration {

    @Bean("creditSqlSessionFactory")
    public SqlSessionFactory creditSqlSessionFactory(
            DataSource dataSource,
            MybatisPlusInterceptor creditMybatisPlusInterceptor) throws Exception {
        var factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setPlugins(creditMybatisPlusInterceptor);

        var configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setCallSettersOnNulls(true);
        configuration.setLocalCacheScope(LocalCacheScope.STATEMENT);
        factory.setConfiguration(configuration);

        return factory.getObject();
    }
}
