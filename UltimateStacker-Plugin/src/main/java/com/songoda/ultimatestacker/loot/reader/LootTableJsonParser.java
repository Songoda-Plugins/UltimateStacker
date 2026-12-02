package com.songoda.ultimatestacker.loot.reader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.songoda.ultimatestacker.loot.DropCondition;
import com.songoda.ultimatestacker.loot.LootCondition;
import com.songoda.ultimatestacker.loot.LootEntry;
import com.songoda.ultimatestacker.loot.LootPool;
import com.songoda.ultimatestacker.loot.LootTable;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionData;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class LootTableJsonParser {

    private LootTableJsonParser() {
    }

    public static LootPool parsePool(JsonObject poolJson) {
        LootPool pool = new LootPool();
        if (poolJson.has("rolls")) {
            JsonElement rolls = poolJson.get("rolls");
            if (rolls.isJsonPrimitive()) {
                pool.setRollsMin(rolls.getAsDouble());
                pool.setRollsMax(rolls.getAsDouble());
            } else if (rolls.isJsonObject()) {
                JsonObject obj = rolls.getAsJsonObject();
                if (obj.has("min")) {
                    pool.setRollsMin(obj.get("min").getAsDouble());
                }
                if (obj.has("max")) {
                    pool.setRollsMax(obj.get("max").getAsDouble());
                }
            }
        }

        if (poolJson.has("entries")) {
            JsonArray arr = poolJson.getAsJsonArray("entries");
            for (JsonElement el : arr) {
                LootEntry entry = parseEntry(el.getAsJsonObject());
                if (entry != null) {
                    pool.getEntries().add(entry);
                }
            }
        }
        if (poolJson.has("conditions")) {
            parseConditions(poolJson.getAsJsonArray("conditions"), pool.getConditions(), pool);
        }

        return pool;
    }

    public static void parseConditions(JsonArray conditionsArr, List<String> list, Object target) {
        LootEntry entry = target instanceof LootEntry ? (LootEntry) target : null;
        LootPool pool = target instanceof LootPool ? (LootPool) target : null;

        for (JsonElement el : conditionsArr) {
            JsonObject cond = el.getAsJsonObject();
            if (!cond.has("condition")) {
                continue;
            }

            String type = cond.get("condition").getAsString();
            if (isCompoundCondition(type) || type.equals("minecraft:random_chance")
                    || type.equals("minecraft:random_chance_with_looting")
                    || type.equals("minecraft:random_chance_with_enchanted_bonus")) {
                LootCondition expression = parseConditionExpression(cond);
                if (expression != null) {
                    if (entry != null) {
                        entry.getConditionExpressions().add(expression);
                    }
                    if (pool != null) {
                        pool.getConditionExpressions().add(expression);
                    }
                }
            } else {
                processCondition(type, cond, list, entry, pool);
            }
        }
    }

    public static boolean isCompoundCondition(String type) {
        return type.equals("minecraft:any_of") || type.equals("minecraft:all_of") || type.equals("minecraft:inverted");
    }

    public static LootCondition parseConditionExpression(JsonObject condition) {
        String type = condition.get("condition").getAsString();
        if (type.equals("minecraft:any_of") || type.equals("minecraft:all_of")) {
            LootCondition expression = new LootCondition(type.equals("minecraft:any_of") ? "ANY_OF" : "ALL_OF");
            if (condition.has("terms")) {
                for (JsonElement term : condition.getAsJsonArray("terms")) {
                    if (term.isJsonObject()) {
                        LootCondition parsed = parseConditionExpression(term.getAsJsonObject());
                        if (parsed != null) {
                            expression.getTerms().add(parsed);
                        }
                    }
                }
            }
            return expression;
        }
        if (type.equals("minecraft:inverted")) {
            LootCondition expression = new LootCondition("NOT");
            if (condition.has("term") && condition.get("term").isJsonObject()) {
                LootCondition term = parseConditionExpression(condition.getAsJsonObject("term"));
                if (term != null) {
                    expression.getTerms().add(term);
                }
            }
            return expression;
        }
        if (type.equals("minecraft:random_chance") || type.equals("minecraft:random_chance_with_looting")
                || type.equals("minecraft:random_chance_with_enchanted_bonus")) {
            LootCondition expression = new LootCondition("RANDOM_CHANCE");
            expression.setChance(condition.has("chance") ? condition.get("chance").getAsDouble()
                    : condition.has("unenchanted_chance") ? condition.get("unenchanted_chance").getAsDouble() : 1.0);
            if (condition.has("enchanted_chance")) {
                JsonObject enchanted = condition.getAsJsonObject("enchanted_chance");
                if (enchanted.has("type") && enchanted.get("type").getAsString().contains("linear")) {
                    expression.setLootingBonus((enchanted.has("base") ? enchanted.get("base").getAsDouble() : expression.getChance()) - expression.getChance());
                }
            }
            return expression;
        }

        List<String> leafConditions = new ArrayList<>();
        processCondition(type, condition, leafConditions, null, null);
        if (leafConditions.isEmpty()) {
            return null;
        }
        LootCondition expression = new LootCondition("ALL_OF");
        for (String leaf : leafConditions) {
            LootCondition leafExpression = new LootCondition("LEAF");
            leafExpression.setValue(leaf);
            expression.getTerms().add(leafExpression);
        }
        return expression;
    }

    public static void processCondition(String type, JsonObject cond, List<String> list, LootEntry entry, LootPool pool) {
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
                        String vType = vehicle.get("type").getAsString().replace("minecraft:", "").toUpperCase(Locale.ROOT);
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
                if (entry != null) {
                    entry.setChance(chance);
                }
                if (pool != null) {
                    pool.setChance(chance);
                }
            }
        } else if (type.equals("minecraft:random_chance_with_looting") || type.equals("minecraft:random_chance_with_enchanted_bonus")) {
            double unenchanted = 1.0;
            if (cond.has("unenchanted_chance")) {
                unenchanted = cond.get("unenchanted_chance").getAsDouble();
            } else if (cond.has("chance")) {
                unenchanted = cond.get("chance").getAsDouble();
            }

            if (entry != null) {
                entry.setChance(unenchanted);
            }
            if (pool != null) {
                pool.setChance(unenchanted);
            }

            if (cond.has("enchanted_chance")) {
                JsonObject enchanted = cond.getAsJsonObject("enchanted_chance");
                if (enchanted.has("type") && enchanted.get("type").getAsString().contains("linear")) {
                    double base = enchanted.has("base") ? enchanted.get("base").getAsDouble() : unenchanted;
                    double bonus = base - unenchanted;
                    bonus = Math.round(bonus * 10000.0) / 10000.0;
                    if (entry != null) {
                        entry.setLootingChanceBonus(bonus);
                    }
                    if (pool != null) {
                        pool.setLootingChanceBonus(bonus);
                    }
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

    public static LootEntry parseEntry(JsonObject json) {
        String type = json.has("type") ? json.get("type").getAsString() : "minecraft:item";
        if (type.equals("minecraft:empty")) {
            return null;
        }

        LootEntry entry = new LootEntry();
        entry.setType(type);
        if (json.has("name")) {
            String name = json.get("name").getAsString();
            if (name.equals("minecraft:air")) {
                return null;
            }

            if (name.endsWith("creeper_drop_music_discs") || name.endsWith("creeper_drop_music_disc")) {
                LootTable subTable = new LootTable("creeper_drop_music_discs");
                subTable.setRollsMin(1);
                subTable.setRollsMax(1);
                for (Material mat : Material.values()) {
                    if (mat.isItem() && (mat.name().startsWith("MUSIC_DISC_") || mat.name().startsWith("RECORD_"))) {
                        LootEntry discEntry = new LootEntry();
                        discEntry.setName("minecraft:" + mat.name().toLowerCase(Locale.ROOT));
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
        if (json.has("weight")) {
            entry.setWeight(json.get("weight").getAsDouble());
        }

        if (json.has("functions")) {
            for (JsonElement el : json.getAsJsonArray("functions")) {
                JsonObject func = el.getAsJsonObject();
                if (!func.has("function")) {
                    continue;
                }
                String name = func.get("function").getAsString();
                if (name.equals("minecraft:set_count")) {
                    parseSetCount(func, entry);
                } else if (name.equals("minecraft:enchanted_count_increase")) {
                    parseLootingIncrease(func, entry);
                } else if (name.equals("minecraft:set_potion")) {
                    parseSetPotion(func, entry);
                } else if (name.equals("minecraft:furnace_smelt")) {
                    entry.setShouldSmelt(true);
                } else if (name.equals("minecraft:set_ominous_bottle_amplifier")) {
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

    public static void parseFrogVariant(JsonObject source, List<String> list) {
        list.add(DropCondition.KILLED_BY_FROG.name());
        if (source.has("type_specific")) {
            JsonObject spec = source.getAsJsonObject("type_specific");
            if (spec.has("variant")) {
                String variant = spec.get("variant").getAsString();
                if (variant.contains("warm")) {
                    list.add(DropCondition.FROG_WARM.name());
                } else if (variant.contains("cold")) {
                    list.add(DropCondition.FROG_COLD.name());
                } else if (variant.contains("temperate")) {
                    list.add(DropCondition.FROG_TEMPERATE.name());
                }
            }
        }
    }

    public static void parseSetPotion(JsonObject funcJson, LootEntry entry) {
        if (!funcJson.has("id")) {
            return;
        }
        String bukkitName = funcJson.get("id").getAsString().replace("minecraft:", "").toUpperCase(Locale.ROOT);
        ItemStack stack = entry.getItemStack();
        if (stack == null || stack.getType() == Material.AIR) {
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

    public static void parseSetCount(JsonObject funcJson, LootEntry entry) {
        if (funcJson.has("count")) {
            JsonElement count = funcJson.get("count");
            if (count.isJsonPrimitive()) {
                int c = count.getAsInt();
                entry.setMinAmount(c);
                entry.setMaxAmount(c);
            } else if (count.isJsonObject()) {
                JsonObject obj = count.getAsJsonObject();
                double min = obj.has("min") ? obj.get("min").getAsDouble() : 1.0;
                double max = obj.has("max") ? obj.get("max").getAsDouble() : 1.0;

                if (min == 0.0 && max > 0) {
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

    public static void parseLootingIncrease(JsonObject func, LootEntry entry) {
        if (func.has("count")) {
            JsonElement count = func.get("count");
            if (count.isJsonPrimitive()) {
                int c = count.getAsInt();
                entry.setLootingMin(c);
                entry.setLootingMax(c);
            } else if (count.isJsonObject()) {
                JsonObject obj = count.getAsJsonObject();
                if (obj.has("min")) {
                    entry.setLootingMin(obj.get("min").getAsInt());
                }
                if (obj.has("max")) {
                    entry.setLootingMax(obj.get("max").getAsInt());
                }
            }
        }
    }

    public static LootEntry cloneEntry(LootEntry original) {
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
        clone.setConditionExpressions(new ArrayList<>(original.getConditionExpressions()));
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
}
