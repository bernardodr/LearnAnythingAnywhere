package com.laa.db;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.laa.IntegrationTest;

/**
 * V20 (the mission card's "Keep in mind" and "Saving for later", issue #89) on a database with routes, as production's
 * has: the preface moves from prompt v3 to v4, and a route an owner put on another version stays where it is.
 */
class MissionPromptMigrationTest extends IntegrationTest {

    private static final String SCHEMA = "v20_check";

    @Autowired
    DataSource dataSource;

    @AfterEach
    void dropSchema() {
        jdbc.sql("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE").update();
    }

    @Test
    void v20MovesOnlyAPrefaceRouteOnV3() {
        migrate("19");
        JdbcClient db = JdbcClient.create(dataSource);
        route(db, "MISSION_INTERVIEW", "v3", true);
        route(db, "MISSION_INTERVIEW", "v2", false); // an old, inactive route: an owner's earlier choice
        route(db, "TUTOR", "v1", true);

        migrate("20");

        assertThat(db.sql("SELECT task || ':' || prompt_version || ':' || active FROM " + SCHEMA + ".model_routes ORDER BY task, prompt_version")
                .query(String.class).list())
                .containsExactly("MISSION_INTERVIEW:v2:false", "MISSION_INTERVIEW:v4:true", "TUTOR:v1:true");
    }

    @Test
    void aNewDatabaseStartsThePrefaceOnV4() {
        assertThat(jdbc.sql("SELECT prompt_version FROM model_routes WHERE task = 'MISSION_INTERVIEW' AND active")
                .query(String.class).single()).isEqualTo("v4");
    }

    private void migrate(String target) {
        Flyway.configure().dataSource(dataSource).schemas(SCHEMA).locations("classpath:db/migration").target(target).load().migrate();
    }

    private static void route(JdbcClient db, String task, String version, boolean active) {
        db.sql("INSERT INTO " + SCHEMA + ".model_routes (task, model_tier, params, prompt_version, fallbacks, active) "
                        + "VALUES (:task, 'LARGE', '{}'::jsonb, :version, '[]'::jsonb, :active)")
                .paramSource(Map.of("task", task, "version", version, "active", active)).update();
    }
}
