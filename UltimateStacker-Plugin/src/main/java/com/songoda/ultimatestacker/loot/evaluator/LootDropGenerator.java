package com.songoda.ultimatestacker.loot.evaluator;

import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.modules.loot.LootContext;
import com.songoda.ultimatestacker.api.modules.loot.PlayerLootSnapshot;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.loot.LootEntry;
import com.songoda.ultimatestacker.loot.LootPool;
import com.songoda.ultimatestacker.loot.LootTable;
import org.bukkit.Material;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;
import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class LootDropGenerator {

    private LootDropGenerator() {
    }

    public static @NotNull Map<ItemStack, BigInteger> generateLoot(
            @NotNull LootContext context,
            @NotNull LootCatalogSnapshot catalog,
            @NotNull MobConfig mobConfig
    ) {
        Entity entity = context.entity();
        String deathCause = context.deathCause();
        if (deathCause == null && entity != null) {
            deathCause = entity.getPersistentDataContainer().get(Keys.LAST_DAMAGE_CAUSE_ENTITY, PersistentDataType.STRING);
        }

        EntityType entityType = context.entityType();
        BigInteger stackAmount = context.stackAmount();
        boolean playerKilled = context.playerKilled();
        boolean playerDamaged = context.playerDamaged();
        PlayerLootSnapshot killerSnapshot = context.killerSnapshot();

        LootTable table = getCatalogLootTable(catalog, entity, entityType);

        if (table == null || table.isEmpty()) {
            LootTable runtimeTable = catalog.runtimeByType().get(entityType);
            if (runtimeTable != null && !runtimeTable.isEmpty()) {
                table = runtimeTable;
            } else {
                if (table == null) {
                    UltimateStacker.getInstance().getLogger().severe(
                            "No loot table object was found or created for " + entityType + ".");
                }
                return new HashMap<>();
            }
        }

        Map<ItemStack, BigInteger> allDrops = new HashMap<>();
        double stackSize = stackAmount.doubleValue();

        // Handle traditional pools (vanilla style)
        if (table.getPools() != null && !table.getPools().isEmpty()) {
            for (LootPool pool : table.getPools()) {
                if (!LootConditionEvaluator.checkConditions(pool.getConditions(), pool.getConditionExpressions(), entity, killerSnapshot, playerKilled, playerDamaged, deathCause)) {
                    continue;
                }

                double rollsPerMob = pool.getRollsMin() + (pool.getRollsMax() - pool.getRollsMin()) * ThreadLocalRandom.current().nextDouble();
                double totalPoolRolls = rollsPerMob * stackSize;
                generatePoolLoot(pool, totalPoolRolls, allDrops, entity, killerSnapshot, playerKilled, playerDamaged, deathCause, catalog, mobConfig);
            }
        }

        // Handle new flattened Loot map format
        if (table.getLoot() != null && !table.getLoot().isEmpty()) {
            for (LootEntry entry : table.getLoot().values()) {
                processEntry(entry, allDrops, entity, killerSnapshot, playerKilled, playerDamaged, stackSize, deathCause, catalog, mobConfig);
            }
        }

        // Handle equipment drops for the physical entity
        if (entity instanceof LivingEntity living) {
            handleEquipmentDrops(living, allDrops, mobConfig);
        }

        return allDrops;
    }

    private static void handleEquipmentDrops(LivingEntity living, Map<ItemStack, BigInteger> drops, MobConfig mobConfig) {
        EntityEquipment equip = living.getEquipment();
        if (equip == null) {
            return;
        }

        checkAndAddEquipment(equip.getItemInMainHand(), equip.getItemInMainHandDropChance(), drops);
        checkAndAddEquipment(equip.getItemInOffHand(), equip.getItemInOffHandDropChance(), drops);
        if (!mobConfig.isDontDropArmor()) {
            checkAndAddEquipment(equip.getHelmet(), equip.getHelmetDropChance(), drops);
            checkAndAddEquipment(equip.getChestplate(), equip.getChestplateDropChance(), drops);
            checkAndAddEquipment(equip.getLeggings(), equip.getLeggingsDropChance(), drops);
            checkAndAddEquipment(equip.getBoots(), equip.getBootsDropChance(), drops);
        }
    }

    private static void checkAndAddEquipment(ItemStack item, float chance, Map<ItemStack, BigInteger> drops) {
        if (item == null || item.getType() == Material.AIR) {
            return;
        }

        if (chance >= 1.0f || ThreadLocalRandom.current().nextFloat() <= chance) {
            ItemStack drop = item.clone();

            boolean found = false;
            for (Map.Entry<ItemStack, BigInteger> entry : drops.entrySet()) {
                if (entry.getKey().isSimilar(drop)) {
                    drops.put(entry.getKey(), entry.getValue().add(BigInteger.ONE));
                    found = true;
                    break;
                }
            }
            if (!found) {
                drops.put(drop, BigInteger.ONE);
            }
        }
    }

    private static void generatePoolLoot(LootPool pool, double totalRolls, Map<ItemStack, BigInteger> drops, Entity entity, PlayerLootSnapshot killerSnapshot, boolean pk, boolean pd, String deathCause, LootCatalogSnapshot catalog, MobConfig mobConfig) {
        generateEntriesLoot(pool.getEntries(), totalRolls, drops, entity, killerSnapshot, pk, pd, deathCause, catalog, mobConfig);
    }

    private static void generateEntriesLoot(Collection<LootEntry> entries, double totalRolls, Map<ItemStack, BigInteger> drops, Entity entity, PlayerLootSnapshot killerSnapshot, boolean pk, boolean pd, String deathCause, LootCatalogSnapshot catalog, MobConfig mobConfig) {
        double totalWeight = entries.stream().mapToDouble(LootEntry::getWeight).sum();
        if (totalWeight <= 0) {
            return;
        }

        if (totalRolls <= 1.0) {
            if (totalRolls < 1.0 && ThreadLocalRandom.current().nextDouble() > totalRolls) {
                return;
            }

            double roll = ThreadLocalRandom.current().nextDouble() * totalWeight;
            double current = 0;

            for (LootEntry entry : entries) {
                current += entry.getWeight();
                if (roll <= current) {
                    processEntry(entry, drops, entity, killerSnapshot, pk, pd, 1.0, deathCause, catalog, mobConfig);
                    break;
                }
            }
        } else {
            for (LootEntry entry : entries) {
                double entryProb = entry.getWeight() / totalWeight;
                double expectedCount = totalRolls * entryProb;
                double stdDev = Math.sqrt(totalRolls * entryProb * (1 - entryProb));

                double calculatedCount = expectedCount + (ThreadLocalRandom.current().nextGaussian() * stdDev);
                long countLong = (long) calculatedCount;
                if (ThreadLocalRandom.current().nextDouble() < (calculatedCount - countLong)) {
                    countLong++;
                }

                double count = Math.max(0, countLong);
                if (count > 0) {
                    processEntry(entry, drops, entity, killerSnapshot, pk, pd, count, deathCause, catalog, mobConfig);
                }
            }
        }
    }

    private static void processEntry(LootEntry entry, Map<ItemStack, BigInteger> drops, Entity entity, PlayerLootSnapshot killerSnapshot, boolean pk, boolean pd, double multiplier, String deathCause, LootCatalogSnapshot catalog, MobConfig mobConfig) {
        if (!LootConditionEvaluator.checkConditions(entry.getConditions(), entry.getConditionExpressions(), entity, killerSnapshot, pk, pd, deathCause)) {
            return;
        }
        handleEntryDrops(entry, drops, entity, killerSnapshot, pk, pd, multiplier, deathCause, catalog, mobConfig);
    }

    private static void handleEntryDrops(LootEntry entry, Map<ItemStack, BigInteger> drops, Entity entity, PlayerLootSnapshot killerSnapshot, boolean pk, boolean pd, double multiplier, String deathCause, LootCatalogSnapshot catalog, MobConfig mobConfig) {
        // Child loot support
        if (entry.getChildLootId() != null || entry.getChildLoot() != null) {
            LootTable childTable = entry.getChildLoot();
            if (childTable == null) {
                childTable = findLootTableById(entry.getChildLootId(), catalog);
            }

            if (childTable != null) {
                double totalChildRolls;
                if (multiplier <= 1.0) {
                    totalChildRolls = entry.getMinChildDrops() == entry.getMaxChildDrops() ?
                            entry.getMinChildDrops() :
                            entry.getMinChildDrops() + (double) ThreadLocalRandom.current().nextInt(entry.getMaxChildDrops() - entry.getMinChildDrops() + 1);
                } else {
                    double avgChildRolls = (entry.getMinChildDrops() + entry.getMaxChildDrops()) / 2.0;
                    totalChildRolls = avgChildRolls * multiplier;
                }

                // Handle traditional pools in child table
                if (childTable.getPools() != null && !childTable.getPools().isEmpty()) {
                    for (LootPool pool : childTable.getPools()) {
                        generatePoolLoot(pool, totalChildRolls, drops, entity, killerSnapshot, pk, pd, deathCause, catalog, mobConfig);
                    }
                }

                // Handle flattened Loot map in child table
                if (childTable.getLoot() != null && !childTable.getLoot().isEmpty()) {
                    if (childTable.getRollsMin() != null && childTable.getRollsMax() != null) {
                        double tableRolls;
                        if (multiplier <= 1.0) {
                            tableRolls = childTable.getRollsMin().equals(childTable.getRollsMax()) ?
                                    childTable.getRollsMin() :
                                    childTable.getRollsMin() + ThreadLocalRandom.current().nextInt(childTable.getRollsMax() - childTable.getRollsMin() + 1);
                        } else {
                            tableRolls = (childTable.getRollsMin() + childTable.getRollsMax()) / 2.0;
                        }

                        double parentRolls = totalChildRolls * tableRolls;
                        generateEntriesLoot(childTable.getLoot().values(), parentRolls, drops, entity, killerSnapshot, pk, pd, deathCause, catalog, mobConfig);
                    } else {
                        for (LootEntry childEntry : childTable.getLoot().values()) {
                            processEntry(childEntry, drops, entity, killerSnapshot, pk, pd, totalChildRolls, deathCause, catalog, mobConfig);
                        }
                    }
                }

                if (!entry.isGuaranteedChildDrop()) {
                    return;
                }
            }
        }

        ItemStack itemSample = entry.getItem();
        Material material = itemSample.getType();

        // Fire Aspect / Smelting logic
        if ((entity != null && entity.getFireTicks() > 0) || killerSnapshot.fireAspectLevel() > 0) {
            Material cooked = LootTableCopier.getSmeltedVersion(material);
            if (cooked != null) {
                material = cooked;
                itemSample = new ItemStack(material);
            }
        }

        if (material == Material.AIR && entry.getItemStack() == null) {
            return;
        }

        int lootingLevel = killerSnapshot.lootingLevel();
        BigInteger totalAmount;

        int minBonus = lootingLevel > 0 ? entry.getLootingMin() : 0;
        int maxBonus = (lootingLevel > 0 ? entry.getLootingMax() : 0) + (entry.isUseVanillaLooting() ? lootingLevel : 0);

        // SINGLE ENTITY LOGIC
        if (multiplier <= 1.0) {
            double finalChance = applyLootingReroll(Math.min(1.0, entry.getChance() + (lootingLevel * entry.getLootingChanceBonus())), lootingLevel, mobConfig);
            if (finalChance < 1.0 && ThreadLocalRandom.current().nextDouble() > finalChance) {
                return;
            }

            int min = entry.getMinAmount() + minBonus;
            int max = entry.getMaxAmount() + maxBonus;
            int range = max - min;
            totalAmount = BigInteger.valueOf(min + (range > 0 ? ThreadLocalRandom.current().nextInt(range + 1) : 0));
        }
        // STACKED ENTITY LOGIC
        else {
            double finalChance = applyLootingReroll(Math.min(1.0, Math.max(0.0, entry.getChance() + (lootingLevel * entry.getLootingChanceBonus()))), lootingLevel, mobConfig);

            double successCount;
            if (finalChance >= 1.0) {
                successCount = multiplier;
            } else if (finalChance <= 0.0) {
                return;
            } else {
                double meanSuccess = multiplier * finalChance;
                double stdDevSuccess = Math.sqrt(multiplier * finalChance * (1.0 - finalChance));
                successCount = meanSuccess + (ThreadLocalRandom.current().nextGaussian() * stdDevSuccess);
            }

            successCount = Math.max(0, Math.min(multiplier, successCount));

            long mobCount = (long) successCount;
            if (ThreadLocalRandom.current().nextDouble() < (successCount - mobCount)) {
                mobCount++;
            }

            if (mobCount <= 0) {
                return;
            }

            double min = entry.getMinAmount() + minBonus;
            double max = entry.getMaxAmount() + maxBonus;
            double range = max - min + 1;

            double mobMean = min + (range - 1) / 2.0;
            double mobVar = (Math.pow(range, 2) - 1) / 12.0;

            double totalMean = mobCount * mobMean;
            double totalStdDev = Math.sqrt(mobCount * mobVar);

            double calculatedAmount = totalMean;
            if (totalStdDev > 0) {
                calculatedAmount += ThreadLocalRandom.current().nextGaussian() * totalStdDev;
            }

            long finalAmount = (long) calculatedAmount;
            if (ThreadLocalRandom.current().nextDouble() < (calculatedAmount - finalAmount)) {
                finalAmount++;
            }

            totalAmount = BigInteger.valueOf(Math.max(0, finalAmount));
        }

        if (totalAmount.compareTo(BigInteger.ZERO) <= 0) {
            return;
        }

        if (entry.getItemStack() != null) {
            ItemStack base = entry.getItemStack().clone();
            BigInteger finalCustomAmount = totalAmount.multiply(BigInteger.valueOf(base.getAmount()));
            addAmountToMap(drops, base, finalCustomAmount);
        } else if (material != Material.AIR) {
            if (itemSample.hasItemMeta()) {
                ItemStack toDrop = itemSample.clone();
                toDrop.setAmount(1);
                addAmountToMap(drops, toDrop, totalAmount);
            } else {
                addAmountToMap(drops, new ItemStack(material), totalAmount);
            }
        }
    }

    private static double applyLootingReroll(double chance, int lootingLevel, MobConfig mobConfig) {
        if (!mobConfig.isRerollCustomDrops() || lootingLevel <= 0 || chance >= 1.0) {
            return chance;
        }
        double rerollChance = (double) lootingLevel / (lootingLevel + 1);
        return chance + (1.0 - chance) * rerollChance;
    }

    private static void addAmountToMap(Map<ItemStack, BigInteger> drops, ItemStack item, BigInteger amount) {
        ItemStack base = item.clone();
        base.setAmount(1);
        drops.merge(base, amount, BigInteger::add);
    }

    public static @NotNull BigInteger generateExp(@NotNull LootContext context, @NotNull LootCatalogSnapshot catalog) {
        Entity entity = context.entity();
        EntityType entityType = context.entityType();
        BigInteger stackAmount = context.stackAmount();
        if (entity instanceof Ageable ageable && !ageable.isAdult()) {
            return BigInteger.ZERO;
        }

        LootTable table = getCatalogLootTable(catalog, entity, entityType);
        if (table == null || table.isEmpty()) {
            LootTable runtimeTable = catalog.runtimeByType().get(entityType);
            if (runtimeTable != null) {
                table = runtimeTable;
            }
        }

        if (table != null && table.getExpMin() != null && table.getExpMax() != null) {
            int min = table.getExpMin();
            int max = table.getExpMax();

            if (min == 0 && max == 0) {
                return BigInteger.ZERO;
            }

            double multiplier = stackAmount.doubleValue();
            if (multiplier > 1.0) {
                double meanPerMob = (min + max) / 2.0;
                double range = max - min + 1;
                double varPerMob = (Math.pow(range, 2) - 1) / 12.0;

                double totalMean = multiplier * meanPerMob;
                double totalStdDev = Math.sqrt(multiplier * varPerMob);

                double calculated = totalMean + (ThreadLocalRandom.current().nextGaussian() * totalStdDev);
                return BigInteger.valueOf(Math.max(0, Math.round(calculated)));
            } else {
                int baseExp = min + (max > min ? ThreadLocalRandom.current().nextInt(max - min + 1) : 0);
                return BigInteger.valueOf(baseExp);
            }
        }

        int vanillaExp = context.vanillaExperience() == null ? 0 : context.vanillaExperience();
        if (vanillaExp <= 0) {
            return BigInteger.ZERO;
        }

        return BigInteger.valueOf(vanillaExp).multiply(stackAmount);
    }

    private static LootTable findLootTableById(String id, LootCatalogSnapshot catalog) {
        if (id == null) {
            return null;
        }
        LootTable table = catalog.byId().get(normalizeTableId(id));
        if (table != null) {
            return table;
        }
        for (LootTable runtimeTable : catalog.runtimeByType().values()) {
            if (runtimeTable.getId().equalsIgnoreCase(id)) {
                return runtimeTable;
            }
        }
        return null;
    }

    private static LootTable getCatalogLootTable(LootCatalogSnapshot catalog, Entity entity, EntityType entityType) {
        String specializedId = LootTableCopier.getSpecializedId(entity);
        if (specializedId != null) {
            LootTable specializedTable = catalog.byId().get(normalizeTableId(specializedId));
            if (specializedTable != null && !specializedTable.isEmpty()) {
                return specializedTable;
            }
        }
        return catalog.byType().get(entityType);
    }

    private static String normalizeTableId(String tableId) {
        return tableId.toLowerCase(Locale.ROOT).replace("_", "/").replace("minecraft:", "");
    }
}
