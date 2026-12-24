package mk.znajko.seed;

import org.springframework.boot.autoconfigure.orm.jpa.EntityManagerFactoryDependsOnPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/** Миграцијата на старата шема мора да заврши пред Hibernate (ddl-auto=update) да ја допре базата. */
@Configuration
public class LegacySchemaConfig {

    @Bean
    public LegacySchemaMigration legacySchemaMigration(DataSource dataSource) {
        return new LegacySchemaMigration(dataSource);
    }

    @Bean
    public static EntityManagerFactoryDependsOnPostProcessor legacySchemaMigrationFirst() {
        return new EntityManagerFactoryDependsOnPostProcessor("legacySchemaMigration");
    }
}
