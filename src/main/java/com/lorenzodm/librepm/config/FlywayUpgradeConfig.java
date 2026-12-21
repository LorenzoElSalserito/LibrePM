package com.lorenzodm.librepm.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Every Flyway run goes through {@link UpgradeGuard}: backup first, failure report on error.
 * The administrative SQLite to MariaDB copy has its own strategy and writes into an empty target.
 */
@Configuration
@ConditionalOnProperty(name = "librepm.remote-migration.enabled", havingValue = "false", matchIfMissing = true)
public class FlywayUpgradeConfig {

    @Bean
    public FlywayMigrationStrategy flywayMigrationStrategy(
            @Value("${librepm.data.path:./data}") String dataPath, ObjectMapper objectMapper) {
        UpgradeGuard guard = new UpgradeGuard(dataPath, objectMapper);
        return guard::upgrade;
    }
}
