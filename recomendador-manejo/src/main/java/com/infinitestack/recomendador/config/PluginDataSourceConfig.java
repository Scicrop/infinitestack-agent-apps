package com.infinitestack.recomendador.config;

import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

/**
 * Connects to the host's destination database, chosen by IS_DESTINATION_DB.
 *
 * The host injects both credential sets (SPRING_DATASOURCE_* and ORACLE_DATASOURCE_*); only the
 * one matching the destination is used, so an Oracle instance never falls back to the Postgres URL.
 */
@Configuration
public class PluginDataSourceConfig {

    @Bean
    @Primary
    public DataSource dataSource(DestinationDbProperties db) {
        if (db.url() == null || db.url().isBlank()) {
            throw new IllegalStateException(db.urlVariable() + " is not set for the current IS_DESTINATION_DB.");
        }
        return DataSourceBuilder.create()
            .url(db.url())
            .username(db.username())
            .password(db.password())
            .driverClassName(db.isOracle() ? "oracle.jdbc.OracleDriver" : "org.postgresql.Driver")
            .build();
    }
}
