package com.songoda.ultimatestacker.migration;

import com.songoda.core.SongodaPlugin;
import com.songoda.core.hooks.internal.ReloadHook;
import com.songoda.core.vinject.annotation.RegisterReloadHook;
import com.songoda.ultimatestacker.UltimateStacker;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Imports legacy locale messages into the current MiniMessage language file.
 */
@Component
@RegisterReloadHook(priority = 100)
public final class LegacyLanguageMigration implements ReloadHook {

    private static final String LANGUAGE_SETTING = "System.Language Mode";
    private static final String IMPORTED_VALUES_FILE = "migration/legacy-language-overrides.yml";
    private static final Pattern PROPERTY_ENTRY = Pattern.compile("^([^\\s:=]+)\\s*=\\s*(.*)$");
    private static final Pattern LEGACY_PLACEHOLDER = Pattern.compile("%([A-Za-z0-9_]+)%");
    private static final Map<String, String> LANGUAGE_KEYS = createLanguageKeyMap();

    /**
     * Imports the configured legacy locale using the plugin's bundled language defaults.
     */
    public static void migrate(UltimateStacker plugin) {
        try (InputStream bundledLanguage = plugin.getResource("lang.yml")) {
            if (bundledLanguage == null) {
                plugin.getLogger().warning(
                        "Cannot import legacy locale messages because lang.yml is missing from the plugin JAR.");
                return;
            }
            migrate(plugin.getDataFolder(), bundledLanguage);
        } catch (IOException | RuntimeException exception) {
            plugin.getLogger().log(Level.WARNING,
                    "Could not import legacy UltimateStacker locale messages; the current lang.yml will be used.",
                    exception);
        }
    }

    public static void migrate(File dataFolder, InputStream bundledLanguage) throws IOException {
        File configFile = new File(dataFolder, "config.yml");
        if (!configFile.isFile()) {
            return;
        }

        YamlConfiguration legacyConfig = loadYaml(configFile.toPath());
        String localeName = legacyConfig.getString(LANGUAGE_SETTING);
        if (localeName == null || !localeName.matches("[A-Za-z0-9_-]+")) {
            return;
        }

        Path localePath = new File(new File(dataFolder, "locales"), localeName + ".lang").toPath();
        if (!Files.isRegularFile(localePath)) {
            return;
        }

        YamlConfiguration defaults = new YamlConfiguration();
        try {
            defaults.loadFromString(new String(bundledLanguage.readAllBytes(), StandardCharsets.UTF_8));
        } catch (InvalidConfigurationException exception) {
            throw new IOException("Could not parse bundled lang.yml", exception);
        }

        Map<String, String> importedValues = readLegacyLocale(localePath);
        Path languagePath = new File(dataFolder, "lang.yml").toPath();
        Path importedValuesPath = new File(dataFolder, IMPORTED_VALUES_FILE).toPath();
        YamlConfiguration language = Files.isRegularFile(languagePath)
                ? loadYaml(languagePath)
                : new YamlConfiguration();
        YamlConfiguration previousImports = Files.isRegularFile(importedValuesPath)
                ? loadYaml(importedValuesPath)
                : new YamlConfiguration();
        YamlConfiguration nextImports = new YamlConfiguration();
        boolean changed = false;

        Map<String, String> previousValues = new LinkedHashMap<>();
        for (String key : previousImports.getKeys(true)) {
            if (previousImports.isConfigurationSection(key)) {
                continue;
            }
            String previousValue = previousImports.getString(key);
            previousValues.put(key, previousValue);
            if (Objects.equals(language.getString(key), previousValue)) {
                String currentLocaleValue = importedValues.get(key);
                if (currentLocaleValue != null) {
                    language.set(key, currentLocaleValue);
                    nextImports.set(key, currentLocaleValue);
                    changed |= !Objects.equals(previousValue, currentLocaleValue);
                } else if (defaults.contains(key)) {
                    language.set(key, defaults.get(key));
                    changed = true;
                } else {
                    language.set(key, null);
                    changed = true;
                }
            }
        }

        for (Map.Entry<String, String> imported : importedValues.entrySet()) {
            String key = imported.getKey();
            if (previousValues.containsKey(key)) {
                continue;
            }
            String currentValue = language.getString(key);
            String defaultValue = defaults.getString(key);
            boolean missingOrDefault = !language.contains(key) || currentValue == null || currentValue.isEmpty()
                    || Objects.equals(currentValue, defaultValue);
            if (missingOrDefault) {
                language.set(key, imported.getValue());
                nextImports.set(key, imported.getValue());
                changed |= !Objects.equals(currentValue, imported.getValue());
            }
        }

        if (!changed && previousImports.getKeys(true).isEmpty()) {
            return;
        }

        File backup = new File(dataFolder, "lang.yml.legacy-locale-" + Instant.now().toEpochMilli() + ".bak");
        if (changed && languagePath.toFile().isFile() && !importedValuesPath.toFile().isFile()) {
            Files.copy(languagePath, backup.toPath(), StandardCopyOption.COPY_ATTRIBUTES);
        }
        if (changed) {
            saveAtomically(language, languagePath);
        }
        saveAtomically(nextImports, importedValuesPath);
    }

    private static Map<String, String> readLegacyLocale(Path localePath) throws IOException {
        String source = Files.readString(localePath, StandardCharsets.UTF_8);
        YamlConfiguration locale = new YamlConfiguration();
        StringBuilder yaml = new StringBuilder();
        Map<String, String> propertyValues = new LinkedHashMap<>();
        for (String line : source.split("\\R", -1)) {
            Matcher matcher = PROPERTY_ENTRY.matcher(line.trim());
            if (matcher.matches()) {
                propertyValues.put(matcher.group(1), unquote(matcher.group(2)));
            } else {
                yaml.append(line).append('\n');
            }
        }

        try {
            locale.loadFromString(yaml.toString());
        } catch (InvalidConfigurationException exception) {
            throw new IOException("Could not parse legacy locale file " + localePath.toAbsolutePath(), exception);
        }
        propertyValues.forEach(locale::set);

        Map<String, String> result = new LinkedHashMap<>();
        for (String legacyKey : locale.getKeys(true)) {
            if (locale.isConfigurationSection(legacyKey)) {
                continue;
            }
            String destinationKey = LANGUAGE_KEYS.get(legacyKey.toLowerCase(Locale.ROOT));
            Object value = locale.get(legacyKey);
            if (destinationKey != null && value != null) {
                String text = value instanceof Iterable<?> lines
                        ? String.join("\n", toStrings(lines))
                        : value.toString();
                result.put(destinationKey, toMiniMessage(text));
            }
        }
        return result;
    }

    private static List<String> toStrings(Iterable<?> values) {
        List<String> lines = new ArrayList<>();
        for (Object value : values) {
            lines.add(String.valueOf(value));
        }
        return lines;
    }

    private static String unquote(String value) {
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
        }
        if (value.length() >= 2 && value.startsWith("'") && value.endsWith("'")) {
            return value.substring(1, value.length() - 1).replace("''", "'");
        }
        return value;
    }

    private static String toMiniMessage(String legacyText) {
        String miniMessage = MiniMessage.miniMessage().serialize(
                LegacyComponentSerializer.legacyAmpersand().deserialize(legacyText));
        Matcher matcher = LEGACY_PLACEHOLDER.matcher(miniMessage);
        StringBuffer converted = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(converted,
                    Matcher.quoteReplacement("<" + matcher.group(1).toLowerCase(Locale.ROOT) + ">"));
        }
        matcher.appendTail(converted);
        return converted.toString();
    }

    private static YamlConfiguration loadYaml(Path file) throws IOException {
        YamlConfiguration configuration = new YamlConfiguration();
        try {
            configuration.load(file.toFile());
        } catch (InvalidConfigurationException exception) {
            throw new IOException("Could not parse YAML file " + file.toAbsolutePath(), exception);
        }
        return configuration;
    }

    private static void saveAtomically(YamlConfiguration configuration, Path destination) throws IOException {
        Path parent = destination.getParent();
        if (!Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        Path temporary = Files.createTempFile(parent, destination.getFileName().toString(), ".tmp");
        try {
            Files.writeString(temporary, configuration.saveToString(), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static Map<String, String> createLanguageKeyMap() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("general.nametag.prefix", "General.Plugin Prefix");
        keys.put("command.give.success", "Spawners.Given");
        keys.put("event.general.nopermission", "General.No Permission");
        keys.put("event.egg.needmore", "Spawners.Insufficient Eggs");
        keys.put("event.egg.sametype", "Spawners.Egg Same Type");
        return Map.copyOf(keys);
    }

    @Override
    public void onReload() {
        if (SongodaPlugin.getInstance() instanceof UltimateStacker plugin) {
            migrate(plugin);
        }
    }
}
