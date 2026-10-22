package com.songoda.ultimatestacker.migration;

import com.songoda.ultimatestacker.UltimateStacker;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Converts legacy UltimateStacker configuration keys before VInject maps configuration beans.
 */
public final class LegacyConfigurationMigration {

    private static final String MIGRATION_MARKER = "ultimate-stacker-config-v1.complete";
    private static final String HOLOGRAM_PLACEHOLDER_MARKER = "ultimate-stacker-config-v2.complete";
    private static final Map<String, String> CONFIG_KEYS = createConfigKeyMap();

    private LegacyConfigurationMigration() {
    }

    public static void migrate(UltimateStacker plugin) {
        migrate(plugin.getDataFolder());
    }

    public static void migrate(File dataFolder) {
        try {
            File migrationDirectory = new File(dataFolder, "migration");
            File legacyMarker = new File(migrationDirectory, MIGRATION_MARKER);
            if (!legacyMarker.isFile()) {
                migrateConfigFile(new File(dataFolder, "config.yml"), true);
                migrateConfigFile(new File(dataFolder, "mobs.yml"), false);
                migrateConfigFile(new File(dataFolder, "items.yml"), false);
                migrateConfigFile(new File(dataFolder, "spawners.yml"), false);
                writeMarker(migrationDirectory, legacyMarker);
            }

            File hologramMarker = new File(migrationDirectory, HOLOGRAM_PLACEHOLDER_MARKER);
            if (!hologramMarker.isFile()) {
                migrateBlockHologramPlaceholder(new File(dataFolder, "config.yml"));
                writeMarker(migrationDirectory, hologramMarker);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not safely migrate legacy UltimateStacker configuration", exception);
        }
    }

    private static void writeMarker(File directory, File marker) throws IOException {
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Could not create configuration migration marker directory");
        }
        Files.writeString(marker.toPath(), Instant.now().toString());
    }

    private static void migrateBlockHologramPlaceholder(File file) throws IOException {
        if (!file.isFile()) {
            return;
        }
        YamlConfiguration config = new YamlConfiguration();
        try {
            config.load(file);
        } catch (InvalidConfigurationException exception) {
            throw new IOException("Could not parse configuration file " + file.getAbsolutePath(), exception);
        }

        String path = "Modules.Blocks.Hologram.Format";
        Object format = config.get(path);
        boolean changed = false;
        if (format instanceof String text && text.contains("<type>")) {
            config.set(path, text.replace("<type>", "<block-name>"));
            changed = true;
        } else if (format instanceof java.util.List<?> lines) {
            java.util.List<String> migratedLines = new java.util.ArrayList<>(lines.size());
            for (Object line : lines) {
                String value = String.valueOf(line);
                String migrated = value.replace("<type>", "<block-name>");
                changed |= !migrated.equals(value);
                migratedLines.add(migrated);
            }
            if (changed) {
                config.set(path, migratedLines);
            }
        }
        if (changed) {
            backup(file);
            saveAtomically(config, file.toPath());
        }
    }

    private static void migrateConfigFile(File file, boolean migrateCoreKeys) throws IOException {
        if (!file.isFile()) {
            return;
        }

        YamlConfiguration config = new YamlConfiguration();
        try {
            config.load(file);
        } catch (InvalidConfigurationException exception) {
            throw new IOException("Could not parse legacy configuration file " + file.getAbsolutePath(), exception);
        }
        if (!containsLegacyKeys(config, migrateCoreKeys)) {
            return;
        }

        backup(file);
        boolean changed = false;
        if (migrateCoreKeys) {
            boolean legacyChunkRadius = (config.contains("Entities.Stack Whole Chunk Radius") || config.contains("Entities.Stack Whole Chunk"))
                    && !config.contains("Modules.Mobs.Stack Whole Chunk Radius");
            for (Map.Entry<String, String> key : CONFIG_KEYS.entrySet()) {
                if (!config.contains(key.getValue()) && config.contains(key.getKey())) {
                    Object value = config.get(key.getKey());
                    if (key.getKey().equals("Entities.Search Radius") && value instanceof Number radius) {
                        value = radius.doubleValue() / 2.0;
                    }
                    if (value instanceof String text && isFormatKey(key.getKey())) {
                        value = toMiniMessage(text);
                        if (key.getValue().endsWith("Holograms.Format") || key.getValue().endsWith("Hologram.Format")) {
                            value = java.util.List.of(value);
                        }
                    }
                    config.set(key.getValue(), value);
                    changed = true;
                }
            }
            if (legacyChunkRadius && !config.contains("Modules.Mobs.Stack Whole Chunk Radius Unit")) {
                config.set("Modules.Mobs.Stack Whole Chunk Radius Unit", "BLOCKS");
                changed = true;
            }
        } else {
            for (String key : config.getKeys(true)) {
                if (!isLegacyTextKey(key)) {
                    continue;
                }
                Object value = config.get(key);
                if (value instanceof String text) {
                    String converted = toMiniMessage(text);
                    if (!converted.equals(text)) {
                        config.set(key, converted);
                        changed = true;
                    }
                }
            }
        }
        changed |= migrateLegacyEggBehavior(config);
        if (changed) {
            saveAtomically(config, file.toPath());
        }
    }

    private static boolean migrateLegacyEggBehavior(YamlConfiguration config) {
        String legacyPath = "Spawners.Eggs Convert Spawners";
        String destinationPath = "Modules.Spawners.Eggs Convert Spawners";
        String disablePath = "Modules.Spawners.Disable Mob Egg Usage";
        String requireEggPath = "Modules.Spawners.Require Egg Per Spawner";
        boolean changed = false;
        if (config.contains(legacyPath) && !config.contains(disablePath)) {
            boolean shouldConvert = config.getBoolean(destinationPath, config.getBoolean(legacyPath, true));
            config.set(disablePath, !shouldConvert);
            changed = true;
        }

        if (config.contains(legacyPath) && !config.contains(requireEggPath)) {
            config.set(requireEggPath, true);
            changed = true;
        }
        return changed;
    }

    private static boolean containsLegacyKeys(YamlConfiguration config, boolean migrateCoreKeys) {
        if (migrateCoreKeys) {
            if (config.contains("System.Language Mode")) {
                return true;
            }
            for (String key : CONFIG_KEYS.keySet()) {
                if (config.contains(key)) {
                    return true;
                }
            }
            return false;
        }
        for (String key : config.getKeys(true)) {
            if (key.endsWith(".Kill Whole Stack") || key.endsWith(".Has Hologram")
                    || key.endsWith(".Display Name") || isLegacyTextKey(key)) {
                return true;
            }
        }
        return false;
    }

    private static void backup(File file) throws IOException {
        File backup = new File(file.getParentFile(), file.getName() + ".ultimate-stacker-legacy-" + Instant.now().toEpochMilli() + ".bak");
        Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.COPY_ATTRIBUTES);
    }

    private static void saveAtomically(YamlConfiguration config, Path destination) throws IOException {
        Path temporary = Files.createTempFile(destination.getParent(), destination.getFileName().toString(), ".tmp");
        try {
            Files.writeString(temporary, config.saveToString());
            try {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static boolean isFormatKey(String key) {
        return key.endsWith("Name Format") || key.endsWith("Hologram Format");
    }

    private static boolean isLegacyTextKey(String key) {
        return key.endsWith(".Display Name") || key.endsWith(".Format") || key.endsWith(".Name Format");
    }

    private static String toMiniMessage(String legacy) {
        String miniMessage = MiniMessage.miniMessage().serialize(LegacyComponentSerializer.legacyAmpersand().deserialize(legacy));
        return miniMessage.replace("{TYPE}", "<type>").replace("{AMT}", "<amount>");
    }

    private static Map<String, String> createConfigKeyMap() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("Main.Stack Search Tick Speed", "Modules.Mobs.Task.Interval");
        keys.put("Main.Instant Stacking", "Modules.Mobs.Instant Stacking");
        keys.put("Main.Disabled Worlds", "Modules.Mobs.Disabled Worlds");
        keys.put("Entities.Enabled", "Modules.Mobs.Enabled");
        keys.put("Entities.Name Format", "Modules.Mobs.Stack Name Format");
        keys.put("Entities.Search Radius", "Modules.Mobs.Merge Radius");
        keys.put("Entities.Max Stack Size", "Modules.Mobs.Max Stack Size");
        keys.put("Entities.Min Stack Amount", "Modules.Mobs.Minimum Stack Amount");
        keys.put("Entities.Holograms Enabled", "Modules.Mobs.Display Stack In Name");
        keys.put("Entities.Only Show Holograms On Look", "Modules.Mobs.Display Stack Name On Look Only");
        keys.put("Entities.Stack Whole Chunk", "Modules.Mobs.Stack Whole Chunk");
        keys.put("Entities.Stack Whole Chunk Radius", "Modules.Mobs.Stack Whole Chunk Radius");
        keys.put("Entities.Max Per Type Stacks Per Chunk", "Modules.Mobs.Max Per Type Stacks Per Chunk");
        keys.put("Entities.Custom Drops.Enabled", "Modules.Mobs.Loot.Enabled");
        keys.put("Entities.Custom Drops.Reroll", "Modules.Mobs.Loot.Reroll");
        keys.put("Entities.Kill Whole Stack On Death", "Modules.Mobs.Kill Whole Stack On Death");
        keys.put("Entities.Instant Kill", "Modules.Mobs.Insta Kill.Causes");
        keys.put("Entities.No Exp For Instant Kills", "Modules.Mobs.Insta Kill.No Experience");
        keys.put("Entities.Dont Drop Armor", "Modules.Mobs.Dont Drop Armor");
        keys.put("Entities.Stack Checks", "Modules.Mobs.Active Checks");
        keys.put("Entities.Split Checks", "Modules.Mobs.Split Checks");
        keys.put("Entities.Only Stack From Spawners", "Modules.Mobs.Stack Only From Spawners");
        keys.put("Entities.Stack Reasons", "Modules.Mobs.Stack Reasons");
        keys.put("Entities.Weapons Arent Equipment", "Modules.Mobs.Weapons Arent Equipment");
        keys.put("Entities.Only Stack On Surface", "Modules.Mobs.Checks.Surface Only");
        keys.put("Entities.Only Stack Flying Down", "Modules.Mobs.Checks.Flying Downwards");
        keys.put("Entities.Use Realistic Weapon Damage", "Modules.Mobs.Realistic Weapon Damage");
        keys.put("Entities.Disable Knockback", "Modules.Mobs.Disable Knockback");
        keys.put("Entities.Shear In One Click", "Modules.Mobs.Shear In One Click");
        keys.put("Entities.Enabled Custom Entity Plugins", "Modules.Mobs.Enabled Custom Entity Plugins");
        keys.put("Entities.Blacklisted Custom Entities", "Modules.Mobs.Blacklisted Custom Entities");
        keys.put("Items.Enabled", "Modules.Items.Enabled");
        keys.put("Items.Holograms Enabled", "Modules.Items.Holograms.Enabled");
        keys.put("Items.Minimum Hologram Stack Size", "Modules.Items.Holograms.Minimum Stack Size");
        keys.put("Items.Show Holograms For Blacklisted Items", "Modules.Items.Holograms.Show For Blacklisted Items");
        keys.put("Items.Max Stack Size", "Modules.Items.Max Stack Size");
        keys.put("Items.Name Format", "Modules.Items.Name Format");
        keys.put("Items.Name Format Reset", "Modules.Items.Name Format Reset");
        keys.put("Items.Stack With Newest", "Modules.Items.Stack With Newest");
        keys.put("Items.Blacklist", "Modules.Items.Disabled Items");
        keys.put("Items.Whitelist", "Modules.Items.Whitelist");
        keys.put("Spawners.Enabled", "Modules.Spawners.Enabled");
        keys.put("Spawners.Holograms Enabled", "Modules.Spawners.Holograms.Enabled");
        keys.put("Spawners.Max Stack Size", "Modules.Spawners.Max Stack Size");
        keys.put("Spawners.Eggs Convert Spawners", "Modules.Spawners.Eggs Convert Spawners");
        keys.put("Spawners.Add Spawners To Inventory On Drop", "Modules.Spawners.Drops.To Inventory");
        keys.put("Spawners.Silk Touch Required", "Modules.Spawners.Drops.Silk Touch Required");
        keys.put("Spawners.Sneak To Receive A Stacked Spawner", "Modules.Spawners.Sneak To Receive A Stacked Spawner");
        keys.put("Spawners.Sneak To Add All", "Modules.Spawners.Sneak To Add All");
        keys.put("Spawners.Prevent Spawners From Exploding", "Modules.Spawners.Prevent Spawners From Exploding");
        keys.put("Spawners.Chance On TNT Explosion", "Modules.Spawners.Chance On TNT Explosion");
        keys.put("Spawners.Chance On Creeper Explosion", "Modules.Spawners.Chance On Creeper Explosion");
        keys.put("Spawners.Nerf Spawner Mobs", "Modules.Spawners.Nerf Spawner Mobs");
        keys.put("Spawners.Name Format", "Modules.Spawners.Holograms.Format");
        keys.put("Blocks.Enabled", "Modules.Blocks.Enabled");
        keys.put("Blocks.Holograms Enabled", "Modules.Blocks.Hologram.Enabled");
        keys.put("Blocks.Allowed Blocks", "Modules.Blocks.Allowed Blocks");
        keys.put("Blocks.Stackable Blocks", "Modules.Blocks.Allowed Blocks");
        keys.put("Blocks.Always Add All", "Modules.Blocks.Always Add All");
        keys.put("Blocks.Max Removeable", "Modules.Blocks.Max Removable");
        keys.put("Blocks.Add To Inventory", "Modules.Blocks.Drop Directly To Player");
        keys.put("Blocks.Name Format", "Modules.Blocks.Hologram.Format");
        keys.put("Items.Show Stack Size For Single", "Modules.Items.Show Stack Size For Single");
        keys.put("Entities.Database purge", "Modules.Mobs.Database Purge Days");
        keys.put("Entities.Clear Lag", "Modules.Mobs.Clear Lag Integration");
        return keys;
    }
}
