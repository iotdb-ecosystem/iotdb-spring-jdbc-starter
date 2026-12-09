package org.iotdb.ecosystem.springjdbc;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@AutoConfiguration
@ConditionalOnClass(name = "org.apache.iotdb.jdbc.IoTDBDriver")
@ConditionalOnProperty(prefix = "spring.datasource.iotdb", name = "url")
@EnableConfigurationProperties(IoTdbProperties.class)
public class IoTdbAutoConfiguration {
    @Bean(name = "iotdbDataSource", destroyMethod = "close")
    @ConditionalOnMissingBean(name = "iotdbDataSource")
    public IoTdbDataSource iotdbDataSource(IoTdbProperties properties) {
        return new IoTdbDataSource(properties);
    }

    @Bean(name = "iotdbJdbcTemplate")
    @ConditionalOnMissingBean(name = "iotdbJdbcTemplate")
    public JdbcTemplate iotdbJdbcTemplate(@Qualifier("iotdbDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}
