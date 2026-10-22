package com.songoda.ultimatestacker;

import com.songoda.ultimatestacker.migration.LegacyConfigurationMigration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LegacyConfigurationMigrationTest {

    @Test
    public void migratesLegacySettingsAndKeepsExistingDestinationValues() throws Exception {
        Path dataFolder = Files.createTempDirectory("ultimate-stacker-config-migration");
        copyFixture("config.yml", dataFolder.resolve("config.yml"));
        copyFixture("mobs.yml", dataFolder.resolve("mobs.yml"));
        copyFixture("items.yml", dataFolder.resolve("items.yml"));
        copyFixture("spawners.yml", dataFolder.resolve("spawners.yml"));

        LegacyConfigurationMigration.migrate(dataFolder.toFile());

        YamlConfiguration config = YamlConfiguration.loadConfiguration(dataFolder.resolve("config.yml").toFile());
        assertEquals(false, config.getBoolean("Modules.Mobs.Enabled"));
        assertEquals(3.5, config.getDouble("Modules.Mobs.Merge Radius"), 0.0);
        assertEquals("BLOCKS", config.getString("Modules.Mobs.Stack Whole Chunk Radius Unit"));
        assertEquals(true, config.getBoolean("Modules.Items.Enabled"));
        assertEquals(true, config.getBoolean("Modules.Spawners.Eggs Convert Spawners"));
        assertEquals(false, config.getBoolean("Modules.Spawners.Disable Mob Egg Usage"));
        assertEquals(true, config.getBoolean("Modules.Spawners.Require Egg Per Spawner"));
        assertEquals(3, config.getInt("Modules.Mobs.Task.Interval"));
        assertTrue(config.getString("Modules.Mobs.Stack Name Format").contains("<type>"));
        assertEquals("en_US", config.getString("System.Language Mode"));

        YamlConfiguration mobs = YamlConfiguration.loadConfiguration(dataFolder.resolve("mobs.yml").toFile());
        assertEquals(true, mobs.getBoolean("Mobs.COW.Kill Whole Stack"));
        YamlConfiguration items = YamlConfiguration.loadConfiguration(dataFolder.resolve("items.yml").toFile());
        assertEquals(false, items.getBoolean("Items.DIAMOND.Has Hologram"));
        assertTrue(items.getString("Items.DIAMOND.Format").contains("<type>"));
        assertTrue(items.getString("Items.DIAMOND.Format").contains("<amount>"));
        YamlConfiguration spawners = YamlConfiguration.loadConfiguration(dataFolder.resolve("spawners.yml").toFile());
        assertEquals(32, spawners.getInt("Spawners.ZOMBIE.Max Stack Size"));
        assertTrue(dataFolder.resolve("migration/ultimate-stacker-config-v1.complete").toFile().isFile());
        assertTrue(dataFolder.toFile().listFiles((directory, name) -> name.endsWith(".bak")).length >= 4);

        LegacyConfigurationMigration.migrate(dataFolder.toFile());
        assertEquals(4, dataFolder.toFile().listFiles((directory, name) -> name.endsWith(".bak")).length);
    }

    @Test
    public void existingModernRadiusTakesPrecedenceAndIsNeverHalved() throws Exception {
        Path dataFolder = Files.createTempDirectory("ultimate-stacker-radius-precedence");
        copyFixture("config.yml", dataFolder.resolve("config.yml"));
        YamlConfiguration source = YamlConfiguration.loadConfiguration(dataFolder.resolve("config.yml").toFile());
        source.set("Modules.Mobs.Merge Radius", 12.0);
        source.save(dataFolder.resolve("config.yml").toFile());

        LegacyConfigurationMigration.migrate(dataFolder.toFile());
        LegacyConfigurationMigration.migrate(dataFolder.toFile());

        YamlConfiguration migrated = YamlConfiguration.loadConfiguration(dataFolder.resolve("config.yml").toFile());
        assertEquals(12.0, migrated.getDouble("Modules.Mobs.Merge Radius"), 0.0);
        assertEquals(7, migrated.getInt("Entities.Search Radius"));
    }

    @Test
    public void existingEggUsageSettingTakesPrecedenceOverLegacyConversionSetting() throws Exception {
        Path dataFolder = Files.createTempDirectory("ultimate-stacker-config-eggs-precedence");
        Files.writeString(dataFolder.resolve("config.yml"), "Spawners:\n  Eggs Convert Spawners: true\nModules:\n  Spawners:\n    Disable Mob Egg Usage: true\n");

        LegacyConfigurationMigration.migrate(dataFolder.toFile());

        YamlConfiguration config = YamlConfiguration.loadConfiguration(dataFolder.resolve("config.yml").toFile());
        assertEquals(true, config.getBoolean("Modules.Spawners.Eggs Convert Spawners"));
        assertEquals(true, config.getBoolean("Modules.Spawners.Disable Mob Egg Usage"));
    }

    @Test
    public void malformedLegacyConfigDoesNotWriteCompletionMarkerOrModifySource() throws Exception {
        Path dataFolder = Files.createTempDirectory("ultimate-stacker-config-migration-invalid");
        String malformedConfig = "Main:\n  Stack Search Tick Speed: [3\n";
        Path configFile = dataFolder.resolve("config.yml");
        Files.writeString(configFile, malformedConfig);

        try {
            LegacyConfigurationMigration.migrate(dataFolder.toFile());
            throw new AssertionError("Expected migration to reject malformed YAML");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getCause() instanceof java.io.IOException);
        }

        assertFalse(dataFolder.resolve("migration/ultimate-stacker-config-v1.complete").toFile().exists());
        assertEquals(malformedConfig, Files.readString(configFile));
    }

    @Test
    public void upgradesBlockHologramTypePlaceholderEvenWhenLegacyMigrationAlreadyCompleted() throws Exception {
        Path dataFolder = Files.createTempDirectory("ultimate-stacker-block-hologram-placeholder");
        Path migrationFolder = Files.createDirectories(dataFolder.resolve("migration"));
        Files.writeString(migrationFolder.resolve("ultimate-stacker-config-v1.complete"), "already migrated");
        Path configFile = dataFolder.resolve("config.yml");
        Files.writeString(configFile, "Modules:\n  Blocks:\n    Hologram:\n      Format:\n        - '<gold><amount>x </gold><white><type>'\n");

        LegacyConfigurationMigration.migrate(dataFolder.toFile());

        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile.toFile());
        assertEquals("<gold><amount>x </gold><white><block-name>",
                config.getStringList("Modules.Blocks.Hologram.Format").get(0));
        assertTrue(migrationFolder.resolve("ultimate-stacker-config-v2.complete").toFile().isFile());
        assertEquals(1, dataFolder.toFile().listFiles((directory, name) -> name.endsWith(".bak")).length);

        LegacyConfigurationMigration.migrate(dataFolder.toFile());
        assertEquals(1, dataFolder.toFile().listFiles((directory, name) -> name.endsWith(".bak")).length);
    }

    private void copyFixture(String name, Path target) throws Exception {
        try (var input = getClass().getResourceAsStream("/legacy-config/" + name)) {
            assertTrue("Missing legacy fixture " + name, input != null);
            Files.copy(input, target);
        }
    }
}
