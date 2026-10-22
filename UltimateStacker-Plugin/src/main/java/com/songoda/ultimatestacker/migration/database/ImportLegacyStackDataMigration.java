package com.songoda.ultimatestacker.migration.database;

import com.songoda.core.database.DataMigration;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

/**
 * Imports durable stack records from the original UltimateStacker tables.
 */
public final class ImportLegacyStackDataMigration extends DataMigration {

    public ImportLegacyStackDataMigration() {
        // UltimateStackerLegacy's last migration is revision 6, so revision 1 would be skipped on upgrade.
        super(7);
    }

    @Override
    public void migrate(Connection connection, String tablePrefix) throws SQLException {
        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            importTable(connection, tablePrefix, "spawners", "stacked_spawners",
                    "id, amount, world, x, y, z",
                    "id, amount, world, x, y, z");
            initializeSpawnerDefaults(connection, tablePrefix + "stacked_spawners");
            importTable(connection, tablePrefix, "blocks", "stacked_blocks",
                    "id, amount, material, world, x, y, z",
                    "id, amount, material, world, x, y, z");
            connection.commit();
        } catch (SQLException exception) {
            connection.rollback();
            throw exception;
        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }
    }

    private void initializeSpawnerDefaults(Connection connection, String table) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE " + table + " SET spawn_rate_multiplier = 1.0 WHERE spawn_rate_multiplier IS NULL");
            statement.executeUpdate("UPDATE " + table + " SET max_nearby_entities = 6 WHERE max_nearby_entities IS NULL");
            statement.executeUpdate("UPDATE " + table + " SET spawn_range = 4 WHERE spawn_range IS NULL");
        }
    }

    private void importTable(Connection connection, String tablePrefix, String sourceTable, String targetTable,
                             String sourceColumns, String targetColumns) throws SQLException {
        String source = tablePrefix + sourceTable;
        String target = tablePrefix + targetTable;
        if (!tableExists(connection.getMetaData(), source)) {
            return;
        }
        if (!tableExists(connection.getMetaData(), target)) {
            throw new SQLException("Destination table is missing for legacy migration: " + target);
        }

        String[] columns = sourceTable.equals("spawners")
                ? new String[]{"id", "amount", "world", "x", "y", "z"}
                : new String[]{"id", "amount", "material", "world", "x", "y", "z"};
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO " + target + " (" + targetColumns + ") SELECT " + sourceColumns
                    + " FROM " + source + " src WHERE NOT EXISTS (SELECT 1 FROM " + target
                    + " dst WHERE dst.id = src.id)");
        }
        verifyRows(connection, connection, source, target, columns);
    }

    private boolean rowsMatch(Object[] sourceValues, ResultSet targetRow, int columnCount) throws SQLException {
        for (int index = 0; index < columnCount; index++) {
            Object targetValue = targetRow.getObject(index + 1);
            if (!valuesMatch(sourceValues[index], targetValue)) {
                return false;
            }
        }
        return true;
    }

    private boolean valuesMatch(Object source, Object target) {
        if (source instanceof Number sourceNumber && target instanceof Number targetNumber) {
            return new BigDecimal(sourceNumber.toString()).compareTo(new BigDecimal(targetNumber.toString())) == 0;
        }
        return Objects.equals(source, target);
    }

    private void verifyRows(Connection sourceConnection, Connection targetConnection, String source, String target,
                            String[] columns) throws SQLException {
        String columnList = String.join(", ", columns);
        String selectSource = "SELECT " + columnList + " FROM " + source;
        String selectTarget = "SELECT " + columnList + " FROM " + target + " WHERE id = ?";
        try (Statement sourceStatement = sourceConnection.createStatement();
             ResultSet sourceRows = sourceStatement.executeQuery(selectSource);
             PreparedStatement targetLookup = targetConnection.prepareStatement(selectTarget)) {
            while (sourceRows.next()) {
                Object[] sourceValues = new Object[columns.length];
                for (int index = 0; index < columns.length; index++) {
                    sourceValues[index] = sourceRows.getObject(index + 1);
                }

                targetLookup.setObject(1, sourceValues[0]);
                try (ResultSet targetRow = targetLookup.executeQuery()) {
                    if (!targetRow.next()) {
                        throw new SQLException("Legacy migration verification found missing row in " + target
                                + " for source ID " + sourceValues[0]);
                    }
                    if (!rowsMatch(sourceValues, targetRow, columns.length)) {
                        throw new SQLException("Legacy migration verification found mismatched row in " + target
                                + " for source ID " + sourceValues[0]);
                    }
                }
            }
        }
    }

    private boolean tableExists(DatabaseMetaData metadata, String tableName) throws SQLException {
        try (ResultSet tables = metadata.getTables(null, null, tableName, new String[]{"TABLE"})) {
            if (tables.next()) {
                return true;
            }
        }
        try (ResultSet tables = metadata.getTables(null, null, tableName.toUpperCase(), new String[]{"TABLE"})) {
            return tables.next();
        }
    }
}
