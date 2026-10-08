package net.vortexdevelopment.ultimatestacker.loot.reader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.ultimatestacker.UltimateStacker;
import net.vortexdevelopment.ultimatestacker.loot.*;
import org.bukkit.Bukkit;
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
import java.util.*;
import java.util.Locale;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

@net.vortexdevelopment.vinject.annotation.component.Component
public class LootableReader {

    @Inject
    private UltimateStacker plugin;

    public static void read(UltimateStacker plugin) {
        File lootTablesFolder = new File(plugin.getDataFolder(), "LootTables");
        if (!lootTablesFolder.exists()) {
            lootTablesFolder.mkdirs();
        }
        
        try {
            new LootableReader().readVanillaLootTablesEarly(plugin);
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to read vanilla loot tables: " + e.getMessage());
        }
    }

    private void readVanillaLootTablesEarly(UltimateStacker plugin) throws Exception {
        this.plugin = plugin;
        readVanillaLootTables();
    }

    /** Paper exposes {@code Bukkit.getMinecraftVersion()}; Spigot does not - parse from {@code getBukkitVersion()}. */
    private static String resolveMinecraftVersion() {
        try {
            return (String) Bukkit.class.getMethod("getMinecraftVersion").invoke(null);
        } catch (ReflectiveOperationException e) {
            String v = Bukkit.getServer().getBukkitVersion();
            int dash = v.indexOf('-');
            return dash > 0 ? v.substring(0, dash) : v;
        }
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
                if (slashesA != slashesB) return Integer.compare(slashesA, slashesB);
                return a.compareTo(b);
            });

            Set<String> allowedToModify = new HashSet<>();
            for (String entityName : sortedNames) {
                String targetName = entityName.contains("/") ? entityName.split("/")[0] : entityName;
                File yamlFile = new File(plugin.getDataFolder(), "LootTables/" + targetName.toLowerCase() + ".yml");
                
                boolean isVariant = entityName.contains("/");
                if (!isVariant) {
                    if (isFileEmptyOrMissing(yamlFile, targetName)) {
                        processLootTableJson(jar.getInputStream(collectedEntries.get(entityName)), entityName);
                        allowedToModify.add(targetName.toLowerCase());
                    }
                } else {
                    // It's a variant. We only merge if we were allowed to create/modify the base file this run
                    if (allowedToModify.contains(targetName.toLowerCase())) {
                        processLootTableJson(jar.getInputStream(collectedEntries.get(entityName)), entityName);
                    }
                }
            }
        }
    }

    private boolean isFileEmptyOrMissing(File file, String key) {
        if (!file.exists()) return true;
        try {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            if (config.getKeys(false).isEmpty()) return true;
            if (!config.contains(key.toUpperCase())) return true;
            ConfigurationSection section = config.getConfigurationSection(key.toUpperCase());
            return section == null || section.getKeys(false).isEmpty();
        } catch (Exception e) {
            return true;
        }
    }

    private void processLootTableJson(InputStream inputStream, String entityName) {
        try {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(inputStream)).getAsJsonObject();
            LootTable table = new LootTable(entityName);
            
            if (json.has("pools")) {
                JsonArray poolsArray = json.getAsJsonArray("pools");
                for (JsonElement poolElement : poolsArray) {
                    JsonObject poolJson = poolElement.getAsJsonObject();
                    LootPool pool = parsePool(poolJson);
                    for (LootEntry entry : pool.getEntries()) {
                        // Inherit pool conditions
                        for (String cond : pool.getConditions()) {
                            if (!entry.getConditions().contains(cond)) {
                                entry.getConditions().add(cond);
                            }
                        }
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
                            org.bukkit.Material rawMaterial = entry.getItem().getType();
                            org.bukkit.Material cookedMaterial = getSmeltedVersion(rawMaterial);
                            
                            if (cookedMaterial != null) {
                                // Create cooked variant
                                LootEntry cookedEntry = cloneEntry(entry);
                                String baseId = entry.getId();
                                if (baseId == null) {
                                    baseId = entry.getName() != null ? entry.getName().replace("minecraft:", "").toLowerCase() : rawMaterial.name().toLowerCase();
                                }
                                cookedEntry.setId(baseId + "_cooked");
                                if (cookedEntry.getName() != null) {
                                    cookedEntry.setName("minecraft:" + cookedMaterial.name().toLowerCase());
                                }
                                if (cookedEntry.getItem() != null) {
                                    //cookedEntry.getItem().setMaterial(cookedMaterial.name());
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
                    variantCondition = "SHEEP_COLOR:" + variant.toUpperCase();
                } else if (finalEntityName.equalsIgnoreCase("axolotl")) {
                    variantCondition = "AXOLOTL_VARIANT:" + variant.toUpperCase();
                } else if (finalEntityName.equalsIgnoreCase("frog")) {
                    variantCondition = "FROG_VARIANT:" + variant.toUpperCase();
                } else if (finalEntityName.equalsIgnoreCase("mooshroom") || finalEntityName.equalsIgnoreCase("mushroom_cow")) {
                    variantCondition = "MOOSHROOM_VARIANT:" + variant.toUpperCase();
                } else if (finalEntityName.equalsIgnoreCase("parrot")) {
                    variantCondition = "PARROT_VARIANT:" + variant.toUpperCase();
                } else if (finalEntityName.equalsIgnoreCase("panda")) {
                    variantCondition = "PANDA_VARIANT:" + variant.toUpperCase();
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
            saveToYaml(table, isVariant);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to process " + entityName + ": " + e.getMessage());
        }
    }


    private LootPool parsePool(JsonObject poolJson) {
        LootPool pool = new LootPool();
        if (poolJson.has("rolls")) {
            JsonElement rolls = poolJson.get("rolls");
            if (rolls.isJsonPrimitive()) {
                pool.setRollsMin(rolls.getAsDouble());
                pool.setRollsMax(rolls.getAsDouble());
            } else if (rolls.isJsonObject()) {
                JsonObject obj = rolls.getAsJsonObject();
                if (obj.has("min")) pool.setRollsMin(obj.get("min").getAsDouble());
                if (obj.has("max")) pool.setRollsMax(obj.get("max").getAsDouble());
            }
        }
        
        if (poolJson.has("entries")) {
            JsonArray arr = poolJson.getAsJsonArray("entries");
            for (JsonElement el : arr) {
                LootEntry entry = parseEntry(el.getAsJsonObject());
                if (entry != null) pool.getEntries().add(entry);
            }
        }
        if (poolJson.has("conditions")) {
            parseConditions(poolJson.getAsJsonArray("conditions"), pool.getConditions(), pool);
        }
        
        return pool;
    }

    private void parseConditions(JsonArray conditionsArr, List<String> list, Object target) {
        LootEntry entry = target instanceof LootEntry ? (LootEntry) target : null;
        LootPool pool = target instanceof LootPool ? (LootPool) target : null;

        for (JsonElement el : conditionsArr) {
            JsonObject cond = el.getAsJsonObject();
            if (!cond.has("condition")) continue;
            
            String type = cond.get("condition").getAsString();
            processCondition(type, cond, list, entry, pool);
        }
    }

    private void processCondition(String type, JsonObject cond, List<String> list, LootEntry entry, LootPool pool) {
        if (type.equals("minecraft:killed_by_player")) {
            list.add(DropCondition.KILLED_BY_PLAYER.name());
        } else if (type.equals("minecraft:entity_properties")) {
            if (cond.has("predicate")) {
                JsonObject pred = cond.getAsJsonObject("predicate");
                if (pred.has("killer_player") && pred.get("killer_player").getAsBoolean()) {
                    list.add(DropCondition.KILLED_BY_PLAYER.name());
                }
                if (pred.has("type")) {
                    String entityType = pred.get("type").getAsString();
                    if (entityType.contains("skeleton")) {
                        list.add(DropCondition.SKELETON_SHOT.name());
                    } else if (entityType.contains("frog")) {
                        list.add(DropCondition.KILLED_BY_FROG.name());
                    }
                }
                if (pred.has("flags")) {
                    JsonObject flags = pred.getAsJsonObject("flags");
                    if (flags.has("is_on_fire")) {
                        boolean onFire = flags.get("is_on_fire").getAsBoolean();
                        list.add(onFire ? DropCondition.ON_FIRE.name() : "!ON_FIRE");
                    }
                    if (flags.has("is_baby")) {
                        boolean isBaby = flags.get("is_baby").getAsBoolean();
                        list.add(isBaby ? DropCondition.IS_BABY.name() : DropCondition.IS_ADULT.name());
                    }
                }
                if (pred.has("vehicle")) {
                    JsonObject vehicle = pred.getAsJsonObject("vehicle");
                    if (vehicle.has("type")) {
                        String vType = vehicle.get("type").getAsString().replace("minecraft:", "").toUpperCase();
                        list.add(DropCondition.VEHICLE.name() + ":" + vType);
                    }
                }
                if (pred.has("type_specific")) {
                    JsonObject spec = pred.getAsJsonObject("type_specific");
                    if (spec.has("is_captain") && spec.get("is_captain").getAsBoolean()) {
                        list.add(DropCondition.RAID_CAPTAIN.name());
                    }
                }
            }
            if (cond.has("entity") && cond.get("entity").getAsString().equals("direct_attacker")) {
                if (cond.toString().contains("smelts_loot") || cond.toString().contains("fire_aspect")) {
                    list.add(DropCondition.KILLED_BY_FIRE_ASPECT.name());
                }
            }
        } else if (type.equals("minecraft:any_of") || type.equals("minecraft:all_of")) {
            if (cond.has("terms")) {
                for (JsonElement term : cond.getAsJsonArray("terms")) {
                    JsonObject termObj = term.getAsJsonObject();
                    if (termObj.has("condition")) {
                        processCondition(termObj.get("condition").getAsString(), termObj, list, entry, pool);
                    }
                }
            }
        } else if (type.equals("minecraft:inverted")) {
            if (cond.has("term")) {
                List<String> subList = new ArrayList<>();
                JsonObject termObj = cond.getAsJsonObject("term");
                if (termObj.has("condition")) {
                    processCondition(termObj.get("condition").getAsString(), termObj, subList, entry, pool);
                    for (String s : subList) {
                        if (s.startsWith("!")) {
                            list.add(s.substring(1));
                        } else {
                            list.add("!" + s);
                        }
                    }
                }
            }
        } else if (type.equals("minecraft:random_chance")) {
            if (cond.has("chance")) {
                double chance = cond.get("chance").getAsDouble();
                if (entry != null) entry.setChance(chance);
                if (pool != null) pool.setChance(chance);
            }
        } else if (type.equals("minecraft:random_chance_with_looting") || type.equals("minecraft:random_chance_with_enchanted_bonus")) {
            double unenchanted = 1.0;
            if (cond.has("unenchanted_chance")) {
                unenchanted = cond.get("unenchanted_chance").getAsDouble();
            } else if (cond.has("chance")) {
                unenchanted = cond.get("chance").getAsDouble();
            }

            if (entry != null) entry.setChance(unenchanted);
            if (pool != null) pool.setChance(unenchanted);

            if (cond.has("enchanted_chance")) {
                JsonObject enchanted = cond.getAsJsonObject("enchanted_chance");
                if (enchanted.has("type") && enchanted.get("type").getAsString().contains("linear")) {
                    double base = enchanted.has("base") ? enchanted.get("base").getAsDouble() : unenchanted;
                    double bonus = base - unenchanted;
                    bonus = Math.round(bonus * 10000.0) / 10000.0;
                    if (entry != null) entry.setLootingChanceBonus(bonus);
                    if (pool != null) pool.setLootingChanceBonus(bonus);
                }
            }
        } else if (type.equals("minecraft:damage_source_properties")) {
            if (cond.has("predicate")) {
                JsonObject pred = cond.getAsJsonObject("predicate");
                if (pred.has("source_entity")) {
                    JsonObject source = pred.getAsJsonObject("source_entity");
                    if (source.has("type") && source.get("type").getAsString().contains("frog")) {
                        parseFrogVariant(source, list);
                    }
                }
            }
        } else {
            list.add(type);
        }
    }


    private LootEntry parseEntry(JsonObject json) {
        String type = json.has("type") ? json.get("type").getAsString() : "minecraft:item";
        if (type.equals("minecraft:empty")) return null;

        LootEntry entry = new LootEntry();
        entry.setType(type);
        if (json.has("name")) {
            String name = json.get("name").getAsString();
            if (name.equals("minecraft:air")) return null;
            
            if (name.endsWith("creeper_drop_music_discs") || name.endsWith("creeper_drop_music_disc")) {
                LootTable subTable = new LootTable("creeper_drop_music_discs");
                subTable.setRollsMin(1);
                subTable.setRollsMax(1);
                for (org.bukkit.Material mat : org.bukkit.Material.values()) {
                    if (mat.isItem() && (mat.name().startsWith("MUSIC_DISC_") || mat.name().startsWith("RECORD_"))) {
                        LootEntry discEntry = new LootEntry();
                        discEntry.setName("minecraft:" + mat.name().toLowerCase());
                        discEntry.setWeight(1.0);
                        discEntry.setChance(1.0);
                        subTable.addEntry(discEntry);
                    }
                }
                entry.setChildLoot(subTable);
                entry.setChance(1.0);
            } else {
                entry.setName(name);
            }
        }
        if (json.has("weight")) entry.setWeight(json.get("weight").getAsDouble());
        
        if (json.has("functions")) {
            for (JsonElement el : json.getAsJsonArray("functions")) {
                JsonObject func = el.getAsJsonObject();
                if (!func.has("function")) continue;
                String name = func.get("function").getAsString();
                if (name.equals("minecraft:set_count")) parseSetCount(func, entry);
                else if (name.equals("minecraft:enchanted_count_increase")) parseLootingIncrease(func, entry);
                else if (name.equals("minecraft:set_potion")) parseSetPotion(func, entry);
                else if (name.equals("minecraft:furnace_smelt")) {
                    entry.setShouldSmelt(true);
                }
                else if (name.equals("minecraft:set_ominous_bottle_amplifier")) {
                    // Inline the 5 levels directly into the entry as a pool with 1 roll
                    LootTable subTable = new LootTable("ominous_bottle_levels");
                    subTable.setRollsMin(1);
                    subTable.setRollsMax(1);
                    for (int i = 0; i < 5; i++) {
                        LootEntry levelEntry = new LootEntry();
                        levelEntry.setName("minecraft:ominous_bottle");
                        levelEntry.setOminousBottleAmplifier(i);
                        levelEntry.setWeight(1.0);
                        subTable.addEntry(levelEntry);
                    }
                    entry.setChildLoot(subTable);
                    entry.setChance(1.0);
                    // Clear outer item data as it now points to the sub-table
                    entry.setName(null);
                    entry.setMinAmount(0);
                    entry.setMaxAmount(0);
                }
            }
        }
        
        if (json.has("conditions")) {
            parseConditions(json.getAsJsonArray("conditions"), entry.getConditions(), entry);
        }
        
        return entry;
    }


    private void parseConditions(JsonArray conditionsArr, List<String> list, LootEntry entry) {
        parseConditions(conditionsArr, list, (Object) entry);
    }


    private void parseFrogVariant(JsonObject source, List<String> list) {
        list.add(DropCondition.KILLED_BY_FROG.name());
        if (source.has("type_specific")) {
            JsonObject spec = source.getAsJsonObject("type_specific");
            if (spec.has("variant")) {
                String variant = spec.get("variant").getAsString();
                if (variant.contains("warm")) list.add(DropCondition.FROG_WARM.name());
                else if (variant.contains("cold")) list.add(DropCondition.FROG_COLD.name());
                else if (variant.contains("temperate")) list.add(DropCondition.FROG_TEMPERATE.name());
            }
        }
    }


    private void parseSetPotion(JsonObject funcJson, LootEntry entry) {
        if (!funcJson.has("id")) {
            return;
        }
        String bukkitName = funcJson.get("id").getAsString().replace("minecraft:", "").toUpperCase(Locale.ROOT);
        ItemStack stack = entry.getItemStack();
        if (stack == null || stack.getType() == org.bukkit.Material.AIR) {
            stack = entry.getItem().clone();
        } else {
            stack = stack.clone();
        }
        if (stack.getItemMeta() instanceof PotionMeta meta) {
            try {
                PotionType type = PotionType.valueOf(bukkitName);
                meta.setBasePotionData(new PotionData(type));
                stack.setItemMeta(meta);
            } catch (IllegalArgumentException ignored) {
            }
        }
        entry.setItemStack(stack);
    }

    private void parseSetCount(JsonObject funcJson, LootEntry entry) {
        if (funcJson.has("count")) {
            JsonElement count = funcJson.get("count");
            if (count.isJsonPrimitive()) {
                int c = count.getAsInt();
                entry.setMinAmount(c); entry.setMaxAmount(c);
            } else if (count.isJsonObject()) {
                JsonObject obj = count.getAsJsonObject();
                double min = obj.has("min") ? obj.get("min").getAsDouble() : 1.0;
                double max = obj.has("max") ? obj.get("max").getAsDouble() : 1.0;

                if (min == 0.0 && max > 0) {
                    // Convert Unif(0, max) to a chance
                    double totalIntegers = max - min + 1;
                    double chance = (max) / totalIntegers;
                    entry.setChance(entry.getChance() * chance);
                    entry.setMinAmount(1);
                    entry.setMaxAmount((int) max);
                } else {
                    entry.setMinAmount((int) min);
                    entry.setMaxAmount((int) max);
                }
            }
        }
    }

    private void parseLootingIncrease(JsonObject func, LootEntry entry) {
        if (func.has("count")) {
            JsonElement count = func.get("count");
            if (count.isJsonPrimitive()) {
                int c = count.getAsInt();
                entry.setLootingMin(c); entry.setLootingMax(c);
            } else if (count.isJsonObject()) {
                JsonObject obj = count.getAsJsonObject();
                if (obj.has("min")) entry.setLootingMin(obj.get("min").getAsInt());
                if (obj.has("max")) entry.setLootingMax(obj.get("max").getAsInt());
            }
        }
    }

    private void saveToYaml(LootTable table, boolean merge) {
        File file = new File(plugin.getDataFolder(), "LootTables/" + table.getId().toLowerCase() + ".yml");
        YamlConfiguration config = new YamlConfiguration();
        
        if (merge && file.exists()) {
            config = YamlConfiguration.loadConfiguration(file);
        }
        
        String key = table.getId().toUpperCase();
        Map<String, Object> newData = serializeTable(table);
        
        if (merge && config.getConfigurationSection(key + ".Loot") != null) {
            // Merge Loot sections
            Map<String, Object> currentLoot = config.getConfigurationSection(key + ".Loot").getValues(false);
            @SuppressWarnings("unchecked")
            Map<String, Object> newLoot = (Map<String, Object>) newData.get("Loot");
            if (newLoot != null) {
                currentLoot.putAll(newLoot);
                newData.put("Loot", currentLoot);
            }
        }

        config.set(key, newData);

        try { config.save(file); } catch (IOException e) { e.printStackTrace(); }
    }

    private Map<String, Object> serializeTable(LootTable table) {
        Map<String, Object> tableMap = new LinkedHashMap<>();
        Map<String, Object> lootMap = new LinkedHashMap<>();
        
        for (LootEntry entry : table.getEntries()) {
            String materialName = entry.getName() != null ? entry.getName().replace("minecraft:", "").toUpperCase() : "AIR";
            String id = entry.getId();
            if (id == null) {
                id = materialName.toLowerCase();
                if (id.equals("air") && entry.getChildLootId() != null) id = entry.getChildLootId().toLowerCase();
                if (id.equals("air") && entry.getChildLoot() != null) id = entry.getChildLoot().getId().toLowerCase();
            }
            lootMap.put(id, serializeEntry(entry));
        }
        
        tableMap.put("Loot", lootMap);
        if (table.getExpMin() != null) tableMap.put("Exp Min", table.getExpMin());
        if (table.getExpMax() != null) tableMap.put("Exp Max", table.getExpMax());
        if (table.getRollsMin() != null) tableMap.put("Rolls Min", table.getRollsMin());
        if (table.getRollsMax() != null) tableMap.put("Rolls Max", table.getRollsMax());
        
        return tableMap;
    }

    private Map<String, Object> serializeEntry(LootEntry entry) {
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
            if (stack == null || stack.getType() == org.bukkit.Material.AIR) {
                stack = entry.getItem();
            }
            if (stack != null && stack.getType() != org.bukkit.Material.AIR) {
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
        
        if (entry.getChildLootId() != null) entryMap.put("Child Loot ID", entry.getChildLootId());
        if (entry.getChildLoot() != null) entryMap.put("Child Loot", serializeTable(entry.getChildLoot()));
        
        if (!entry.getConditions().isEmpty()) entryMap.put("Conditions", entry.getConditions());
        
        return entryMap;
    }


    private File findServerJar(String version) {
        File root = new File(".");
        File versions = new File(root, "versions");
        if (versions.exists() && versions.isDirectory()) {
            File vDir = new File(versions, version);
            if (vDir.exists() && vDir.isDirectory()) {
                File[] fs = vDir.listFiles();
                if (fs != null) {
                    for (File f : fs) if (f.getName().endsWith(".jar") && f.getName().contains(version)) return f;
                }
            }
        }
        File[] rfs = root.listFiles();
        if (rfs != null) {
            for (File f : rfs) if (f.getName().endsWith(".jar") && (f.getName().contains("paper") || f.getName().contains("spigot") || f.getName().contains("server"))) return f;
        }
        return null;
    }

    private LootEntry cloneEntry(LootEntry original) {
        LootEntry clone = new LootEntry();
        clone.setType(original.getType());
        clone.setName(original.getName());
        clone.setWeight(original.getWeight());
        clone.setQuality(original.getQuality());
        clone.setMinAmount(original.getMinAmount());
        clone.setMaxAmount(original.getMaxAmount());
        clone.setLootingMin(original.getLootingMin());
        clone.setLootingMax(original.getLootingMax());
        clone.setConditions(new ArrayList<>(original.getConditions()));
        clone.setChildLootId(original.getChildLootId());
        clone.setGuaranteedChildDrop(original.isGuaranteedChildDrop());
        clone.setMinChildDrops(original.getMinChildDrops());
        clone.setMaxChildDrops(original.getMaxChildDrops());
        clone.setChildLoot(original.getChildLoot());
        clone.setChance(original.getChance());
        clone.setLootingChanceBonus(original.getLootingChanceBonus());
        clone.setOminousBottleAmplifier(original.getOminousBottleAmplifier());
        clone.setMinStackSize(original.getMinStackSize());
        clone.setPerStackScaling(original.isPerStackScaling());
        if (original.getItemStack() != null) {
            clone.setItemStack(original.getItemStack().clone());
        }
        return clone;
    }

    private org.bukkit.Material getSmeltedVersion(org.bukkit.Material raw) {
        return switch (raw) {
            case BEEF -> org.bukkit.Material.COOKED_BEEF;
            case PORKCHOP -> org.bukkit.Material.COOKED_PORKCHOP;
            case CHICKEN -> org.bukkit.Material.COOKED_CHICKEN;
            case MUTTON -> org.bukkit.Material.COOKED_MUTTON;
            case RABBIT -> org.bukkit.Material.COOKED_RABBIT;
            case COD -> org.bukkit.Material.COOKED_COD;
            case SALMON -> org.bukkit.Material.COOKED_SALMON;
            case POTATO -> org.bukkit.Material.BAKED_POTATO;
            default -> null;
        };
    }

}
