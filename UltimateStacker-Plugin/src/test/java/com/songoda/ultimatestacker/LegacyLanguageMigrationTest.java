package com.songoda.ultimatestacker;

import com.songoda.ultimatestacker.migration.LegacyLanguageMigration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class LegacyLanguageMigrationTest {

    @Test
    public void importsBundledLegacyLocaleAndMiniMessagePlaceholders() throws Exception {
        Path dataFolder = Files.createTempDirectory("ultimate-stacker-language-migration");
        Files.writeString(dataFolder.resolve("config.yml"), "System:\n  Language Mode: en_US\n");
        Path locales = Files.createDirectories(dataFolder.resolve("locales"));
        copyFixture("en_US.lang", locales.resolve("en_US.lang"));

        migrate(dataFolder);

        YamlConfiguration language = YamlConfiguration.loadConfiguration(dataFolder.resolve("lang.yml").toFile());
        assertTrue(language.getString("General.Plugin Prefix").contains("<dark_gray>"));
        assertTrue(language.getString("General.No Permission").contains("<red>"));
        assertTrue(language.getString("Spawners.Given").contains("<type>"));
        assertTrue(language.getString("Spawners.Insufficient Eggs").contains("<amount>"));
        assertTrue(language.getString("Spawners.Egg Same Type").contains("<type>s"));
        assertTrue(dataFolder.resolve("migration/legacy-language-overrides.yml").toFile().isFile());
    }

    @Test
    public void preservesCustomCurrentLanguageEntries() throws Exception {
        Path dataFolder = Files.createTempDirectory("ultimate-stacker-language-custom");
        Files.writeString(dataFolder.resolve("config.yml"), "System:\n  Language Mode: en_US\n");
        Files.createDirectories(dataFolder.resolve("locales"));
        copyFixture("en_US.lang", dataFolder.resolve("locales/en_US.lang"));
        Files.writeString(dataFolder.resolve("lang.yml"), "General:\n  Plugin Prefix: 'Custom server prefix'\n");

        migrate(dataFolder);

        YamlConfiguration language = YamlConfiguration.loadConfiguration(dataFolder.resolve("lang.yml").toFile());
        assertEquals("Custom server prefix", language.getString("General.Plugin Prefix"));
        assertTrue(language.getString("General.No Permission").contains("<red>"));
    }

    @Test
    public void updatesImportedMessagesOnReloadAndKeepsManualOverrides() throws Exception {
        Path dataFolder = Files.createTempDirectory("ultimate-stacker-language-reload");
        Path config = dataFolder.resolve("config.yml");
        Files.writeString(config, "System:\n  Language Mode: en_US\n");
        Path locales = Files.createDirectories(dataFolder.resolve("locales"));
        copyFixture("en_US.lang", locales.resolve("en_US.lang"));
        migrate(dataFolder);

        YamlConfiguration language = YamlConfiguration.loadConfiguration(dataFolder.resolve("lang.yml").toFile());
        language.set("General.No Permission", "Custom permission message");
        language.save(dataFolder.resolve("lang.yml").toFile());
        Files.writeString(locales.resolve("fr_FR.lang"), "event.general.nopermission = \"&cNon autorise.\"\n");
        Files.writeString(config, "System:\n  Language Mode: fr_FR\n");

        migrate(dataFolder);

        language = YamlConfiguration.loadConfiguration(dataFolder.resolve("lang.yml").toFile());
        assertEquals("Custom permission message", language.getString("General.No Permission"));
        assertTrue(language.getString("Spawners.Insufficient Eggs").contains("<amount>"));
    }

    private void migrate(Path dataFolder) throws Exception {
        try (InputStream defaults = getClass().getResourceAsStream("/lang.yml")) {
            assertTrue("Missing current language defaults", defaults != null);
            LegacyLanguageMigration.migrate(dataFolder.toFile(), defaults);
        }
    }

    private void copyFixture(String name, Path target) throws Exception {
        try (InputStream input = getClass().getResourceAsStream("/legacy-config/" + name)) {
            assertTrue("Missing legacy locale fixture " + name, input != null);
            Files.copy(input, target);
        }
    }
}
