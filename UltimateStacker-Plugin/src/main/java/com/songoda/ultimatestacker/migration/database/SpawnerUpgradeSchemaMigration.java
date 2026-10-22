package com.songoda.ultimatestacker.migration.database;

import com.songoda.core.database.DataMigration;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Adds persisted spawner upgrade values to databases created by earlier releases.
 */
public final class SpawnerUpgradeSchemaMigration extends DataMigration {

    public SpawnerUpgradeSchemaMigration() {
        super(8);
    }

    @Override
    public void migrate(Connection connection, String tablePrefix) throws SQLException {
        String table = tablePrefix + "stacked_spawners";
        addColumnIfMissing(connection, table, "spawn_count", "INTEGER");
        addColumnIfMissing(connection, table, "base_min_spawn_delay", "INTEGER");
        addColumnIfMissing(connection, table, "base_max_spawn_delay", "INTEGER");
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE " + table + " SET spawn_count = 4 WHERE spawn_count IS NULL");
        }
    }

    private void addColumnIfMissing(Connection connection, String table, String column, String type) throws SQLException {
        if (hasColumn(connection.getMetaData(), table, column)) {
            return;
        }
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + column + " " + type);
        }
    }

    private boolean hasColumn(DatabaseMetaData metadata, String table, String column) throws SQLException {
        for (String tableName : new String[]{table, table.toUpperCase(), table.toLowerCase()}) {
            try (ResultSet columns = metadata.getColumns(null, null, tableName, null)) {
                while (columns.next()) {
                    if (column.equalsIgnoreCase(columns.getString("COLUMN_NAME"))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
