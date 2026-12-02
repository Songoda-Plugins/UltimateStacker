package com.songoda.ultimatestacker.database.migrations;

import com.songoda.ultimatestacker.migration.database.SpawnerUpgradeSchemaMigration;
import org.junit.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class SpawnerUpgradeSchemaMigrationTest {

    @Test
    public void addsUpgradeColumnsAndInitializesExistingRows() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:ultimatestacker_upgrade_migration;DB_CLOSE_DELAY=-1")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE ultimatestacker_stacked_spawners (id BIGINT PRIMARY KEY, amount BIGINT NOT NULL, spawn_rate_multiplier DOUBLE, max_nearby_entities INTEGER, spawn_range INTEGER)");
                statement.execute("INSERT INTO ultimatestacker_stacked_spawners (id, amount) VALUES (1, 3)");
            }

            SpawnerUpgradeSchemaMigration migration = new SpawnerUpgradeSchemaMigration();
            assertEquals(8, migration.getRevision());
            migration.migrate(connection, "ultimatestacker_");
            migration.migrate(connection, "ultimatestacker_");

            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT spawn_count, base_min_spawn_delay, base_max_spawn_delay FROM ultimatestacker_stacked_spawners WHERE id = 1")) {
                result.next();
                assertEquals(4, result.getInt("spawn_count"));
                assertNull(result.getObject("base_min_spawn_delay"));
                assertNull(result.getObject("base_max_spawn_delay"));
            }
        }
    }
}
