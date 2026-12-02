package com.songoda.ultimatestacker.database.migrations;

import com.songoda.ultimatestacker.migration.database.ImportLegacyStackDataMigration;
import org.junit.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class ImportLegacyStackDataMigrationTest {

    @Test
    public void importsLegacyRowsIdempotentlyAndPreservesSourceTables() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:ultimatestacker_migration;DB_CLOSE_DELAY=-1")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE ultimatestacker_spawners (id INTEGER PRIMARY KEY, amount INTEGER NOT NULL, world VARCHAR(255) NOT NULL, x DOUBLE NOT NULL, y DOUBLE NOT NULL, z DOUBLE NOT NULL)");
                statement.execute("CREATE TABLE ultimatestacker_blocks (id INTEGER PRIMARY KEY, amount INTEGER NOT NULL, material VARCHAR(255) NOT NULL, world VARCHAR(255) NOT NULL, x DOUBLE NOT NULL, y DOUBLE NOT NULL, z DOUBLE NOT NULL)");
                statement.execute("CREATE TABLE ultimatestacker_host_entities (id INTEGER PRIMARY KEY, uuid VARCHAR(36), create_duplicates BOOLEAN)");
                statement.execute("CREATE TABLE ultimatestacker_stacked_spawners (id BIGINT PRIMARY KEY, amount BIGINT NOT NULL, world VARCHAR(255), x DOUBLE, y DOUBLE, z DOUBLE, spawn_rate_multiplier DOUBLE, max_nearby_entities INTEGER, spawn_range INTEGER)");
                statement.execute("CREATE TABLE ultimatestacker_stacked_blocks (id BIGINT PRIMARY KEY, amount BIGINT NOT NULL, material VARCHAR(255), world VARCHAR(255), x DOUBLE, y DOUBLE, z DOUBLE)");
                statement.execute("INSERT INTO ultimatestacker_spawners VALUES (14, 9, 'world_nether', 32.5, 65.0, -10.5)");
                statement.execute("INSERT INTO ultimatestacker_blocks VALUES (27, 12, 'DIAMOND_BLOCK', 'world', 1.0, 80.0, 2.0)");
                statement.execute("INSERT INTO ultimatestacker_host_entities VALUES (1, '00000000-0000-0000-0000-000000000001', TRUE)");
            }

            ImportLegacyStackDataMigration migration = new ImportLegacyStackDataMigration();
            assertEquals(7, migration.getRevision());
            migration.migrate(connection, "ultimatestacker_");
            migration.migrate(connection, "ultimatestacker_");

            assertEquals(1, count(connection, "ultimatestacker_spawners"));
            assertEquals(1, count(connection, "ultimatestacker_blocks"));
            assertEquals(1, count(connection, "ultimatestacker_host_entities"));
            assertEquals(1, count(connection, "ultimatestacker_stacked_spawners"));
            assertEquals(1, count(connection, "ultimatestacker_stacked_blocks"));

            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT id, amount, world, x, y, z FROM ultimatestacker_stacked_spawners")) {
                assertTrue(result.next());
                assertEquals(14, result.getInt("id"));
                assertEquals(9, result.getInt("amount"));
                assertEquals("world_nether", result.getString("world"));
                assertEquals(32.5, result.getDouble("x"), 0.0);
            }
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT spawn_rate_multiplier, max_nearby_entities, spawn_range FROM ultimatestacker_stacked_spawners")) {
                assertTrue(result.next());
                assertEquals(1.0, result.getDouble("spawn_rate_multiplier"), 0.0);
                assertEquals(6, result.getInt("max_nearby_entities"));
                assertEquals(4, result.getInt("spawn_range"));
            }
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT id, amount, material, world FROM ultimatestacker_stacked_blocks")) {
                assertTrue(result.next());
                assertEquals(27, result.getInt("id"));
                assertEquals(12, result.getInt("amount"));
                assertEquals("DIAMOND_BLOCK", result.getString("material"));
                assertEquals("world", result.getString("world"));
            }
        }
    }

    @Test
    public void refusesConflictingDestinationRowsWithoutChangingEitherSide() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:ultimatestacker_migration_conflict;DB_CLOSE_DELAY=-1")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE ultimatestacker_spawners (id INTEGER PRIMARY KEY, amount INTEGER NOT NULL, world VARCHAR(255) NOT NULL, x DOUBLE NOT NULL, y DOUBLE NOT NULL, z DOUBLE NOT NULL)");
                statement.execute("CREATE TABLE ultimatestacker_stacked_spawners (id BIGINT PRIMARY KEY, amount BIGINT NOT NULL, world VARCHAR(255), x DOUBLE, y DOUBLE, z DOUBLE, spawn_rate_multiplier DOUBLE, max_nearby_entities INTEGER, spawn_range INTEGER)");
                statement.execute("INSERT INTO ultimatestacker_spawners VALUES (2, 5, 'world', 1.0, 2.0, 3.0)");
                statement.execute("INSERT INTO ultimatestacker_stacked_spawners (id, amount, world, x, y, z) VALUES (2, 8, 'world', 1.0, 2.0, 3.0)");
            }

            ImportLegacyStackDataMigration migration = new ImportLegacyStackDataMigration();
            assertThrows(java.sql.SQLException.class, () -> migration.migrate(connection, "ultimatestacker_"));
            assertEquals(1, count(connection, "ultimatestacker_spawners"));
            assertEquals(1, count(connection, "ultimatestacker_stacked_spawners"));
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT amount FROM ultimatestacker_stacked_spawners WHERE id = 2")) {
                assertTrue(result.next());
                assertEquals(8, result.getInt(1));
            }
        }
    }

    private int count(Connection connection, String table) throws Exception {
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return result.next() ? result.getInt(1) : 0;
        }
    }
}
