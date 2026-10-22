package com.songoda.ultimatestacker.loot.reader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.loot.DropCondition;
import com.songoda.ultimatestacker.loot.LootCondition;
import com.songoda.ultimatestacker.loot.LootEntry;
import com.songoda.ultimatestacker.loot.LootPool;
import com.songoda.ultimatestacker.loot.LootTable;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionData;
import org.bukkit.potion.PotionType;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.logging.Level;

public class LootableReader {

    private final UltimateStacker plugin;

    private LootableReader(UltimateStacker plugin) {
        this.plugin = plugin;
    }

    public static void read(UltimateStacker plugin) {
        File lootTablesFolder = new File(plugin.getDataFolder(), "LootTables");
        if (!lootTablesFolder.exists()) {
            lootTablesFolder.mkdirs();
        }

        try {
            new LootableReader(plugin).readVanillaLootTables();
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to read vanilla loot tables: " + e.getMessage());
        }
    }

    private static String resolveMinecraftVersion() {
        return Bukkit.getMinecraftVersion();
    }

    public void readVanillaLootTables() throws Exception {
        String version = resolveMinecraftVersion();
        File serverJar = findServerJar(version);

        if (serverJar == null || !serverJar.exists()) {
            plugin.getLogger().warning("Could not find server JAR to read vanilla loot tables.");
            return;
        }

        try (JarFile jar = new JarFile(serverJar)) {
            Enumeration<JarEntry> entries = jar.entries();
            String[] possiblePaths = {"data/minecraft/loot_tables/entities/", "data/minecraft/loot_table/entities/"};

            Map<String, JarEntry> collectedEntries = new TreeMap<>(); // TreeMap sorts by key
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();

                for (String path : possiblePaths) {
                    if (name.startsWith(path) && name.endsWith(".json")) {
                        String fileName = name.substring(path.length());
                        String entityName = fileName.replace(".json", "");
                        collectedEntries.put(entityName, entry);
                    }
                }
            }

            // Sort entries so base names (sheep) come before variants (sheep/white)
            List<String> sortedNames = new ArrayList<>(collectedEntries.keySet());
            sortedNames.sort((a, b) -> {
                int slashesA = a.length() - a.replace("/", "").length();
                int slashesB = b.length() - b.replace("/", "").length();
                if (slashesA != slashesB) {
                    return Integer.compare(slashesA, slashesB);
                }
                return a.compareTo(b);
            });

            Set<String> allowedToModify = new HashSet<>();
            for (String entityName : sortedNames) {
                String targetName = entityName.contains("/") ? entityName.split("/")[0] : entityName;
                File yamlFile = new File(plugin.getDataFolder(), "LootTables/" + targetName.toLowerCase(Locale.ROOT) + ".yml");

                boolean isVariant = entityName.contains("/");
                if (!isVariant) {
                    if (isFileEmptyOrMissing(yamlFile, targetName)) {
                        processLootTableJson(jar.getInputStream(collectedEntries.get(entityName)), entityName);
                        allowedToModify.add(targetName.toLowerCase(Locale.ROOT));
                    }
                } else {
                    // It's a variant. We only merge if we were allowed to create/modify the base file this run
                    if (allowedToModify.contains(targetName.toLowerCase(Locale.ROOT))) {
                        processLootTableJson(jar.getInputStream(collectedEntries.get(entityName)), entityName);
                    }
                }
            }
        }
    }

    private boolean isFileEmptyOrMissing(File file, String key) {
        if (!file.exists()) {
            return true;
        }
        try {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            if (config.getKeys(false).isEmpty()) {
                return true;
            }
            if (!config.contains(key.toUpperCase(Locale.ROOT))) {
                return true;
            }
            ConfigurationSection section = config.getConfigurationSection(key.toUpperCase(Locale.ROOT));
            return section == null || section.getKeys(false).isEmpty();
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Could not read existing loot table " + file + "; preserving it", e);
            return false;
        }
    }

    private void processLootTableJson(InputStream inputStream, String entityName) {
        try (InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            LootTable table = new LootTable(entityName);

            if (json.has("pools")) {
                JsonArray poolsArray = json.getAsJsonArray("pools");
                for (JsonElement poolElement : poolsArray) {
                    JsonObject poolJson = poolElement.getAsJsonObject();
                    LootPool pool = LootTableJsonParser.parsePool(poolJson);
                    for (LootEntry entry : pool.getEntries()) {
                        // Inherit pool conditions
                        for (String cond : pool.getConditions()) {
                            if (!entry.getConditions().contains(cond)) {
                                entry.getConditions().add(cond);
                            }
                        }
                        entry.getConditionExpressions().addAll(pool.getConditionExpressions());
                        // Inherit pool chance
                        if (pool.getChance() != 1.0) {
                            entry.setChance(entry.getChance() * pool.getChance());
                        }
                        if (pool.getLootingChanceBonus() != 0) {
                            entry.setLootingChanceBonus(entry.getLootingChanceBonus() + pool.getLootingChanceBonus());
                        }

                        if (pool.getRollsMin() != 1.0 || pool.getRollsMax() != 1.0) {
                            entry.setMinAmount((int) (entry.getMinAmount() * pool.getRollsMin()));
                            entry.setMaxAmount((int) (entry.getMaxAmount() * pool.getRollsMax()));
                        }

                        if (entry.isShouldSmelt()) {
                            Material rawMaterial = entry.getItem().getType();
                            Material cookedMaterial = com.songoda.ultimatestacker.loot.evaluator.LootTableCopier.getSmeltedVersion(rawMaterial);

                            if (cookedMaterial != null) {
                                // Create cooked variant
                                LootEntry cookedEntry = LootTableJsonParser.cloneEntry(entry);
                                String baseId = entry.getId();
                                if (baseId == null) {
                                    baseId = entry.getName() != null ? entry.getName().replace("minecraft:", "").toLowerCase(Locale.ROOT) : rawMaterial.name().toLowerCase(Locale.ROOT);
                                }
                                cookedEntry.setId(baseId + "_cooked");
                                if (cookedEntry.getName() != null) {
                                    cookedEntry.setName("minecraft:" + cookedMaterial.name().toLowerCase(Locale.ROOT));
                                }
                                if (cookedEntry.getItem() != null) {
                                    ItemStack cookedStack = cookedEntry.getItem();
                                    cookedStack.setType(cookedMaterial);
                                }

                                // Add conditions to raw entry
                                entry.addCondition("!SMELTED_LOOT");

                                // Add conditions to cooked entry
                                cookedEntry.addCondition(DropCondition.SMELTED_LOOT.name());

                                table.addEntry(entry);
                                table.addEntry(cookedEntry);
                                continue;
                            }
                        }

                        table.addEntry(entry);
                    }
                }
            }
            boolean isVariant = entityName.contains("/");
            String finalEntityName = entityName;
            String variantCondition = null;

            if (isVariant) {
                String[] parts = entityName.split("/");
                finalEntityName = parts[0];
                String variant = parts[1];

                if (finalEntityName.equalsIgnoreCase("sheep")) {
                    variantCondition = "SHEEP_COLOR:" + variant.toUpperCase(Locale.ROOT);
                } else if (finalEntityName.equalsIgnoreCase("axolotl")) {
                    variantCondition = "AXOLOTL_VARIANT:" + variant.toUpperCase(Locale.ROOT);
                } else if (finalEntityName.equalsIgnoreCase("frog")) {
                    variantCondition = "FROG_VARIANT:" + variant.toUpperCase(Locale.ROOT);
                } else if (finalEntityName.equalsIgnoreCase("mooshroom") || finalEntityName.equalsIgnoreCase("mushroom_cow")) {
                    variantCondition = "MOOSHROOM_VARIANT:" + variant.toUpperCase(Locale.ROOT);
                } else if (finalEntityName.equalsIgnoreCase("parrot")) {
                    variantCondition = "PARROT_VARIANT:" + variant.toUpperCase(Locale.ROOT);
                } else if (finalEntityName.equalsIgnoreCase("panda")) {
                    variantCondition = "PANDA_VARIANT:" + variant.toUpperCase(Locale.ROOT);
                }
            }

            if (variantCondition != null) {
                for (LootEntry entry : table.getEntries()) {
                    if (!entry.getConditions().contains(variantCondition)) {
                        entry.getConditions().add(variantCondition);
                    }
                }
            }

            table.setId(finalEntityName);
            LootTableYamlSerializer.saveToYaml(plugin, table, isVariant);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to process " + entityName + ": " + e.getMessage());
        }
    }


    private File findServerJar(String version) {
        File root = new File(".");
        File versions = new File(root, "versions");
        if (versions.exists() && versions.isDirectory()) {
            File vDir = new File(versions, version);
            if (vDir.exists() && vDir.isDirectory()) {
                File[] fs = vDir.listFiles();
                if (fs != null) {
                    for (File f : fs) {
                        if (f.getName().endsWith(".jar") && f.getName().contains(version)) {
                            return f;
                        }
                    }
                }
            }
        }
        File[] rfs = root.listFiles();
        if (rfs != null) {
            for (File f : rfs) {
                if (f.getName().endsWith(".jar") && (f.getName().contains("paper") || f.getName().contains("server"))) {
                    return f;
                }
            }
        }
        return null;
    }

}
