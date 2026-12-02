package com.songoda.ultimatestacker.loot.reader;

import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.loot.LootCondition;
import com.songoda.ultimatestacker.loot.LootEntry;
import com.songoda.ultimatestacker.loot.LootTable;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

public final class LootTableYamlSerializer {

    private LootTableYamlSerializer() {
    }

    public static void saveToYaml(UltimateStacker plugin, LootTable table, boolean merge) {
        File file = new File(plugin.getDataFolder(), "LootTables/" + table.getId().toLowerCase(Locale.ROOT) + ".yml");
        YamlConfiguration config = new YamlConfiguration();

        if (merge && file.exists()) {
            config = YamlConfiguration.loadConfiguration(file);
        }

        String key = table.getId().toUpperCase(Locale.ROOT);
        Map<String, Object> newData = serializeTable(table);

        if (merge && config.getConfigurationSection(key + ".Loot") != null) {
            Map<String, Object> currentLoot = config.getConfigurationSection(key + ".Loot").getValues(false);
            @SuppressWarnings("unchecked")
            Map<String, Object> newLoot = (Map<String, Object>) newData.get("Loot");
            if (newLoot != null) {
                currentLoot.putAll(newLoot);
                newData.put("Loot", currentLoot);
            }
        }

        config.set(key, newData);

        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not save imported loot table " + file, e);
        }
    }

    public static Map<String, Object> serializeTable(LootTable table) {
        Map<String, Object> tableMap = new LinkedHashMap<>();
        Map<String, Object> lootMap = new LinkedHashMap<>();

        for (LootEntry entry : table.getEntries()) {
            String materialName = entry.getName() != null ? entry.getName().replace("minecraft:", "").toUpperCase(Locale.ROOT) : "AIR";
            String id = entry.getId();
            if (id == null) {
                id = materialName.toLowerCase(Locale.ROOT);
                if (id.equals("air") && entry.getChildLootId() != null) {
                    id = entry.getChildLootId().toLowerCase(Locale.ROOT);
                }
                if (id.equals("air") && entry.getChildLoot() != null) {
                    id = entry.getChildLoot().getId().toLowerCase(Locale.ROOT);
                }
            }
            lootMap.put(id, serializeEntry(entry));
        }

        tableMap.put("Loot", lootMap);
        if (table.getExpMin() != null) {
            tableMap.put("Exp Min", table.getExpMin());
        }
        if (table.getExpMax() != null) {
            tableMap.put("Exp Max", table.getExpMax());
        }
        if (table.getRollsMin() != null) {
            tableMap.put("Rolls Min", table.getRollsMin());
        }
        if (table.getRollsMax() != null) {
            tableMap.put("Rolls Max", table.getRollsMax());
        }

        return tableMap;
    }

    public static Map<String, Object> serializeEntry(LootEntry entry) {
        Map<String, Object> entryMap = new LinkedHashMap<>();

        boolean isChildOnly = (entry.getChildLootId() != null || entry.getChildLoot() != null) && !entry.isGuaranteedChildDrop();

        if (!isChildOnly) {
            entryMap.put("Min", entry.getMinAmount());
            entryMap.put("Max", entry.getMaxAmount());

            if (entry.getName() != null) {
                entryMap.put("Name", entry.getName());
            }
            if (entry.getOminousBottleAmplifier() != null) {
                entryMap.put("Ominous Bottle Amplifier", entry.getOminousBottleAmplifier());
            }
            ItemStack stack = entry.getItemStack();
            if (stack == null || stack.getType() == Material.AIR) {
                stack = entry.getItem();
            }
            if (stack != null && stack.getType() != Material.AIR) {
                entryMap.put("Item", stack.serialize());
            }
        }

        entryMap.put("Weight", entry.getWeight());
        entryMap.put("Quality", entry.getQuality());
        entryMap.put("Looting Min", entry.getLootingMin());
        entryMap.put("Looting Max", entry.getLootingMax());
        entryMap.put("Use Vanilla Looting", entry.isUseVanillaLooting());
        entryMap.put("Guaranteed Child Drop", entry.isGuaranteedChildDrop());
        entryMap.put("Min Child Drops", entry.getMinChildDrops());
        entryMap.put("Max Child Drops", entry.getMaxChildDrops());
        entryMap.put("Chance", entry.getChance());
        entryMap.put("Looting Chance Bonus", entry.getLootingChanceBonus());
        entryMap.put("Min Stack Size", entry.getMinStackSize());
        entryMap.put("Per Stack Scaling", entry.isPerStackScaling());
        entryMap.put("shouldSmelt", entry.isShouldSmelt());

        if (entry.getChildLootId() != null) {
            entryMap.put("Child Loot ID", entry.getChildLootId());
        }
        if (entry.getChildLoot() != null) {
            entryMap.put("Child Loot", serializeTable(entry.getChildLoot()));
        }

        if (!entry.getConditions().isEmpty()) {
            entryMap.put("Conditions", entry.getConditions());
        }
        if (!entry.getConditionExpressions().isEmpty()) {
            entryMap.put("Condition Expressions", entry.getConditionExpressions().stream()
                    .map(LootTableYamlSerializer::serializeConditionExpression)
                    .toList());
        }

        return entryMap;
    }

    public static Map<String, Object> serializeConditionExpression(LootCondition condition) {
        Map<String, Object> serialized = new LinkedHashMap<>();
        serialized.put("Type", condition.getType());
        if (condition.getValue() != null) {
            serialized.put("Value", condition.getValue());
        }
        if ("RANDOM_CHANCE".equals(condition.getType())) {
            serialized.put("Chance", condition.getChance());
            serialized.put("Looting Bonus", condition.getLootingBonus());
        }
        if (condition.getTerms() != null && !condition.getTerms().isEmpty()) {
            serialized.put("Terms", condition.getTerms().stream()
                    .map(LootTableYamlSerializer::serializeConditionExpression)
                    .toList());
        }
        return serialized;
    }
}
