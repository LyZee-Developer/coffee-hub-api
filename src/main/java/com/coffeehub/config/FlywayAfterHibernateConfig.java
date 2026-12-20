package com.coffeehub.config;

import jakarta.persistence.EntityManagerFactory;
import lombok.extern.slf4j.Slf4j;
import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Runs Flyway AFTER Hibernate (owner's choice 2026-12-20, "option 2").
 * <p>
 * Normal Spring Boot order is Flyway first, then Hibernate. Here Hibernate creates the tables from the @Entity classes
 * ({@code ddl-auto=update}) and the migration files then add what we keep in SQL (the indexes). So a migration may only
 * use tables and columns that the entities already define. Careful with renames: Hibernate adds the new column before
 * the script runs, so a rename script must move the data and drop the old column instead of RENAME COLUMN.
 */
@Configuration
@Slf4j
public class FlywayAfterHibernateConfig {

    /** Stops Spring Boot's own Flyway run (the one before Hibernate); {@link #flywayAfterHibernate} runs it instead. */
    @Bean
    public FlywayMigrationStrategy skipFlywayBeforeHibernate() {
        return flyway -> log.debug("Flyway is run after Hibernate by FlywayAfterHibernateConfig.");
    }

    /**
     * Depends on the EntityManagerFactory, so it runs once Hibernate has created/updated the tables. Skipped when
     * Flyway is switched off (spring.flyway.enabled=false, e.g. in ApplicationWiringTest).
     */
    @Bean
    public InitializingBean flywayAfterHibernate(EntityManagerFactory entityManagerFactory,
            ObjectProvider<Flyway> flyway) {
        return () -> flyway.ifAvailable(Flyway::migrate);
    }
}
