package dev.template.api.support;

import java.util.List;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.JdbcTemplate;

/** Truncates the application tables (not Flyway, ShedLock, JobRunr or JaVers bookkeeping). */
@TestComponent
public class DatabaseCleaner {

    private final JdbcTemplate jdbc;
    private List<String> tables;

    public DatabaseCleaner(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void clean() {
        if (tables == null) {
            tables = jdbc.queryForList("""
                    select table_name from information_schema.tables
                    where table_schema = 'public' and table_type = 'BASE TABLE'
                      and table_name <> 'flyway_schema_history'
                      and table_name not like 'jobrunr%'
                      and table_name not like 'jv\\_%'
                    """, String.class);
        }
        if (!tables.isEmpty()) {
            jdbc.execute("TRUNCATE TABLE " + String.join(", ", tables) + " CASCADE");
        }
    }
}
