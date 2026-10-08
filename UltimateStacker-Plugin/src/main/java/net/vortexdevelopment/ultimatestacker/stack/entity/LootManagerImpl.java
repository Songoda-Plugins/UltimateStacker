package net.vortexdevelopment.ultimatestacker.stack.entity;

import net.vortexdevelopment.vinject.annotation.Inject;

import net.vortexdevelopment.vinject.annotation.component.Component;
import com.songoda.core.compatibility.entity.CompatibleEntity;
import com.songoda.core.compatibility.entity.impl.CompatibleFrog;
import net.vortexdevelopment.ultimatestacker.api.modules.loot.LootManager;
import net.vortexdevelopment.ultimatestacker.loot.*;
import net.vortexdevelopment.ultimatestacker.config.LootTablesConfig;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import net.vortexdevelopment.ultimatestacker.api.common.Keys;

import java.math.BigInteger;
import java.util.*;

@Component
public class LootManagerImpl implements LootManager {

    @Inject
    private LootTablesConfig lootTablesConfig;

    private final Map<EntityType, LootTable> runtimeLootTables = new HashMap<>();
    private final Random random = new Random();

    @Override
    public Object getLootTable(Entity entity) {
        String specializedId = getSpecializedId(entity);
        if (specializedId != null) {
            LootTable table = findLootTable(specializedId);
            if (table != null && !table.isEmpty()) {
                return table;
            }
        }
        return getLootTable(entity.getType());
    }

    private LootTable findLootTable(String id) {
        if (lootTablesConfig != null) {
            List<LootTable> tables = lootTablesConfig.getTables();
            if (tables != null) {
                for (LootTable table : tables) {
                    if (matches(table.getId(), id)) return table;
                }
            }
        }
        return null;
    }

    private String getSpecializedId(Entity entity) {
        if (entity instanceof Sheep sheep) {
            return "sheep/" + sheep.getColor().toString().toLowerCase();
        }
        if (CompatibleEntity.FROG.isEntity(entity)) {
            CompatibleFrog frog = new CompatibleFrog(entity);
            return "frog/" + frog.getVariant().toString().toLowerCase();
        }
        if (entity instanceof Cat cat) {
            //return "cat/" + cat.getCatType().getKey().getKey().toLowerCase();
            // Modern version with reflection
            try {
                // Should be a NamespacedKey
                NamespacedKey catType = (NamespacedKey) cat.getClass().getMethod("getCatType").invoke(cat);
                if (catType != null) {
                    return "cat/" + catType.getKey().toLowerCase();
                }
            } catch (Exception e) {
                // Fallback to 1.18.2 API
                return "cat/" + cat.getCatType().name().toLowerCase();
            }
        }
        if (entity instanceof Villager villager) {
            return "villager/" + villager.getVillagerType().getKey().getKey().toLowerCase() + "/" + villager.getProfession().toString().toLowerCase();
        }
        if (entity instanceof ZombieVillager zv) {
            return "zombie_villager/" + zv.getVillagerType().getKey().getKey().toLowerCase() + "/" + zv.getVillagerProfession().toString().toLowerCase();
        }
        if (entity instanceof MushroomCow mooshroom) {
            return "mooshroom/" + mooshroom.getVariant().toString().toLowerCase();
        }
        if (entity instanceof Parrot parrot) {
            return "parrot/" + parrot.getVariant().toString().toLowerCase();
        }
        if (entity instanceof Panda panda) {
            return "panda/" + panda.getMainGene().toString().toLowerCase();
        }
        return null;
    }

    public Object getLootTable(EntityType entityType) {
        String id = entityType.name().toLowerCase();
        if (lootTablesConfig != null) {
            List<LootTable> tables = lootTablesConfig.getTables();
            if (tables != null) {
                for (LootTable table : tables) {
                    if (table.getEntityTypeEnum() == entityType) return table;
                    if (matches(table.getId(), id)) return table;
                }
            }
            
            // Create and add if not found in config
            LootTable table = new LootTable(entityType);
            if (tables != null) {
                tables.add(table);
            } else {
                runtimeLootTables.put(entityType, table);
            }
            return table;
        }
        
        return runtimeLootTables.computeIfAbsent(entityType, LootTable::new);
    }

    public void setLootTable(EntityType entityType, Object lootTable) {
        runtimeLootTables.put(entityType, (LootTable) lootTable);
    }

    public void addLootEntry(EntityType entityType, Object entry) {
        LootTable table = (LootTable) getLootTable(entityType);
        table.addEntry((LootEntry) entry);
    }

    public void removeLootEntry(EntityType entityType, Object entry) {
        LootTable table = (LootTable) getLootTable(entityType);
        if (table != null) {
            table.removeEntry((LootEntry) entry);
        }
    }

    @Override
    public Object getLootTable(String id) {
        if (lootTablesConfig != null) {
            List<LootTable> tables = lootTablesConfig.getTables();
            if (tables != null) {
                for (LootTable table : tables) {
                    if (matches(table.getId(), id)) return table;
                }
            }
            
            // Create new
            LootTable table = new LootTable(id);
            if (tables != null) tables.add(table);
            return table;
        }
        return null;
    }

    private boolean matches(String tableId, String inputId) {
        if (tableId == null || inputId == null) return false;
        String normalizedTable = tableId.toLowerCase().replace("_", "/");
        String normalizedInput = inputId.toLowerCase().replace("_", "/").replace("minecraft:", "");
        return normalizedTable.equals(normalizedInput);
    }

    @Override
    public void addLootEntry(String tableId, Object entry) {
        LootTable table = (LootTable) getLootTable(tableId);
        if (table != null) table.addEntry((LootEntry) entry);
    }

    @Override
    public void removeLootEntry(String tableId, Object entry) {
        LootTable table = (LootTable) getLootTable(tableId);
        if (table != null) table.removeEntry((LootEntry) entry);
    }

    @Override
    public Map<ItemStack, BigInteger> generateLoot(Entity entity, EntityType entityType, BigInteger stackAmount, 
                                       Player killer, boolean playerKilled, boolean playerDamaged, String deathCause) {
        LootTable table = (LootTable) getLootTable(entity);
        
        if (table == null) {
            System.err.println("[LootManager] CRITICAL: No loot table object found or created for " + entityType);
            return new HashMap<>();
        }

        if (table.isEmpty()) {
            LootTable runtimeTable = runtimeLootTables.get(entityType);
            if (runtimeTable != null && !runtimeTable.isEmpty()) {
                table = runtimeTable;
            } else {
                return new HashMap<>();
            }
        }

        Map<ItemStack, BigInteger> allDrops = new HashMap<>();
        double stackSize = stackAmount.doubleValue();
        

        // Handle traditional pools (vanilla style)
        if (table.getPools() != null && !table.getPools().isEmpty()) {
            for (LootPool pool : table.getPools()) {
                if (!checkConditions(pool.getConditions(), entity, killer, playerKilled, playerDamaged, deathCause)) {
                    continue;
                }

                double rollsPerMob = pool.getRollsMin() + (pool.getRollsMax() - pool.getRollsMin()) * random.nextDouble();
                double totalPoolRolls = rollsPerMob * stackSize;
                generatePoolLoot(pool, totalPoolRolls, allDrops, entity, killer, playerKilled, playerDamaged, deathCause);
            }
        }

        // Handle new flattened Loot map format
        if (table.getLoot() != null && !table.getLoot().isEmpty()) {
            for (LootEntry entry : table.getLoot().values()) {
                processEntry(entry, allDrops, entity, killer, playerKilled, playerDamaged, stackSize, deathCause);
            }
        }

        // Handle equipment drops for the physical entity
        if (entity instanceof LivingEntity living) {
            handleEquipmentDrops(living, allDrops);
        }

        return allDrops;
    }

    private void handleEquipmentDrops(LivingEntity living, Map<ItemStack, BigInteger> drops) {
        EntityEquipment equip = living.getEquipment();
        if (equip == null) return;

        checkAndAddEquipment(equip.getItemInMainHand(), equip.getItemInMainHandDropChance(), drops);
        checkAndAddEquipment(equip.getItemInOffHand(), equip.getItemInOffHandDropChance(), drops);
        checkAndAddEquipment(equip.getHelmet(), equip.getHelmetDropChance(), drops);
        checkAndAddEquipment(equip.getChestplate(), equip.getChestplateDropChance(), drops);
        checkAndAddEquipment(equip.getLeggings(), equip.getLeggingsDropChance(), drops);
        checkAndAddEquipment(equip.getBoots(), equip.getBootsDropChance(), drops);
    }

    private void checkAndAddEquipment(ItemStack item, float chance, Map<ItemStack, BigInteger> drops) {
        if (item == null || item.getType() == Material.AIR) return;
        
        // In vanilla, equipment drop chance is usually 0.085 (8.5%)
        // If it was picked up by the mob, it's often > 1.0
        if (chance >= 1.0f || random.nextFloat() <= chance) {
            ItemStack drop = item.clone();
            
            // Equipment is usually unique (durability/enchants), so we handle it carefully
            // But if it's identical, we can stack it in the result map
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

    private void generatePoolLoot(LootPool pool, double totalRolls, Map<ItemStack, BigInteger> drops, Entity entity, Player killer, boolean pk, boolean pd, String deathCause) {
        generateEntriesLoot(pool.getEntries(), totalRolls, drops, entity, killer, pk, pd, deathCause);
    }

    private void generateEntriesLoot(Collection<LootEntry> entries, double totalRolls, Map<ItemStack, BigInteger> drops, Entity entity, Player killer, boolean pk, boolean pd, String deathCause) {
        double totalWeight = entries.stream().mapToDouble(LootEntry::getWeight).sum();
        if (totalWeight <= 0) return;

        if (totalRolls <= 1.0) {
            if (totalRolls < 1.0 && random.nextDouble() > totalRolls) return;

            double roll = random.nextDouble() * totalWeight;
            double current = 0;

            for (LootEntry entry : entries) {
                current += entry.getWeight();
                if (roll <= current) {
                    processEntry(entry, drops, entity, killer, pk, pd, 1.0, deathCause);
                    break;
                }
            }
        } else {
            for (LootEntry entry : entries) {
                double entryProb = entry.getWeight() / totalWeight;
                double expectedCount = totalRolls * entryProb;
                double stdDev = Math.sqrt(totalRolls * entryProb * (1 - entryProb));

                double calculatedCount = expectedCount + (random.nextGaussian() * stdDev);
                long countLong = (long) calculatedCount;
                if (random.nextDouble() < (calculatedCount - countLong)) {
                    countLong++;
                }

                double count = Math.max(0, countLong);
                if (count > 0) {
                    processEntry(entry, drops, entity, killer, pk, pd, count, deathCause);
                }
            }
        }
    }

    private void processEntry(LootEntry entry, Map<ItemStack, BigInteger> drops, Entity entity, Player killer, boolean pk, boolean pd, double multiplier, String deathCause) {
        if (!checkConditions(entry.getConditions(), entity, killer, pk, pd, deathCause)) return;
        handleEntryDrops(entry, drops, entity, killer, pk, pd, multiplier, deathCause);
    }

    private void handleEntryDrops(LootEntry entry, Map<ItemStack, BigInteger> drops, Entity entity, Player killer, boolean pk, boolean pd, double multiplier, String deathCause) {
        // Child loot support
        if (entry.getChildLootId() != null || entry.getChildLoot() != null) {
            LootTable childTable = entry.getChildLoot();
            if (childTable == null) {
                childTable = (LootTable) findLootTableById(entry.getChildLootId());
            }
            
            if (childTable != null) {
                double totalChildRolls;
                if (multiplier <= 1.0) {
                    totalChildRolls = entry.getMinChildDrops() == entry.getMaxChildDrops() ? 
                            entry.getMinChildDrops() : 
                            entry.getMinChildDrops() + (double) random.nextInt(entry.getMaxChildDrops() - entry.getMinChildDrops() + 1);
                } else {
                    double avgChildRolls = (entry.getMinChildDrops() + entry.getMaxChildDrops()) / 2.0;
                    totalChildRolls = avgChildRolls * multiplier;
                }
                
                // Handle traditional pools in child table
                if (childTable.getPools() != null && !childTable.getPools().isEmpty()) {
                    for (LootPool pool : childTable.getPools()) {
                        generatePoolLoot(pool, totalChildRolls, drops, entity, killer, pk, pd, deathCause);
                    }
                }

                // Handle flattened Loot map in child table
                if (childTable.getLoot() != null && !childTable.getLoot().isEmpty()) {
                    if (childTable.getRollsMin() != null && childTable.getRollsMax() != null) {
                        // Treat flattened map as a pool
                        double tableRolls;
                        if (multiplier <= 1.0) {
                             tableRolls = childTable.getRollsMin().equals(childTable.getRollsMax()) ? 
                                     childTable.getRollsMin() : 
                                     childTable.getRollsMin() + random.nextInt(childTable.getRollsMax() - childTable.getRollsMin() + 1);
                        } else {
                            tableRolls = (childTable.getRollsMin() + childTable.getRollsMax()) / 2.0;
                        }

                        double parentRolls = totalChildRolls * tableRolls;
                        
                        generateEntriesLoot(childTable.getLoot().values(), parentRolls, drops, entity, killer, pk, pd, deathCause);
                    } else {
                        for (LootEntry childEntry : childTable.getLoot().values()) {
                            processEntry(childEntry, drops, entity, killer, pk, pd, totalChildRolls, deathCause);
                        }
                    }
                }
                
                if (!entry.isGuaranteedChildDrop()) return;
            }
        }

        ItemStack itemSample = entry.getItem();
        Material material = itemSample.getType();

        // Fire Aspect / Smelting logic
        if (entity.getFireTicks() > 0 || (killer != null && killer.getInventory().getItemInMainHand().getEnchantmentLevel(Enchantment.FIRE_ASPECT) > 0)) {
            Material cooked = getSmeltedVersion(material);
            if (cooked != null) {
                material = cooked;
                itemSample = new ItemStack(material);
            }
        }

        if (material == Material.AIR && entry.getItemStack() == null) return;

        int lootingLevel = 0;
        if (killer != null) {
            Enchantment looting = getLootingEnchantment();
            if (looting != null) {
                lootingLevel = killer.getInventory().getItemInMainHand().getEnchantmentLevel(looting);
            }
        }

        BigInteger totalAmount;

        int minBonus = lootingLevel > 0 ? entry.getLootingMin() : 0;
        int maxBonus = (lootingLevel > 0 ? entry.getLootingMax() : 0) + (entry.isUseVanillaLooting() ? lootingLevel : 0);

        // SINGLE ENTITY LOGIC
        if (multiplier <= 1.0) {
            // Check chances
            double finalChance = Math.min(1.0, entry.getChance() + (lootingLevel * entry.getLootingChanceBonus()));
            if (finalChance < 1.0 && random.nextDouble() > finalChance) return;

            // Calculate Amount
            int min = entry.getMinAmount() + minBonus;
            int max = entry.getMaxAmount() + maxBonus;
            int range = max - min;
            totalAmount = BigInteger.valueOf(min + (range > 0 ? random.nextInt(range + 1) : 0));
        } 
        
        // STACKED ENTITY LOGIC
        else {
            // 1. Determine Success Count (How many mobs dropped the item?)
            // We approximate the Binomial Distribution B(n, p) with a Normal Distribution
            double finalChance = Math.min(1.0, Math.max(0.0, entry.getChance() + (lootingLevel * entry.getLootingChanceBonus())));
            
            double successCount;
            if (finalChance >= 1.0) {
                successCount = multiplier;
            } else if (finalChance <= 0.0) {
                return; // 0% chance
            } else {
                double meanSuccess = multiplier * finalChance;
                double stdDevSuccess = Math.sqrt(multiplier * finalChance * (1.0 - finalChance));
                successCount = meanSuccess + (random.nextGaussian() * stdDevSuccess);
            }
            
            // Allow for a little bit of "lucky" variance or rounding, but clamp to sensible bounds
            successCount = Math.max(0, Math.min(multiplier, successCount));
            
            // Probabilistic rounding for the count of mobs
            long mobCount = (long) successCount;
            if (random.nextDouble() < (successCount - mobCount)) {
                mobCount++;
            }

            if (mobCount <= 0) return;

            // 2. Determine Total Amount (How much did those mobs drop?)
            // Each mob drops Unif(min, max + looting). We approximate Sum(Unif) with Normal Distribution.
            
            double min = entry.getMinAmount() + minBonus;
            double max = entry.getMaxAmount() + maxBonus;
            double range = max - min + 1;
            
            double mobMean = min + (range - 1) / 2.0;
            double mobVar = (Math.pow(range, 2) - 1) / 12.0;
            
            // Total Stack Stats (Sum of N independent variables)
            // Mean_total = N * Mean_single
            // Var_total = N * Var_single
            // StdDev_total = sqrt(N * Var_single)
            
            double totalMean = mobCount * mobMean;
            double totalStdDev = Math.sqrt(mobCount * mobVar);
            
            double calculatedAmount = totalMean;
            if (totalStdDev > 0) {
                 calculatedAmount += random.nextGaussian() * totalStdDev;
            }
            
            // Probabilistic rounding for final amount
            long finalAmount = (long) calculatedAmount;
            if (random.nextDouble() < (calculatedAmount - finalAmount)) {
                finalAmount++;
            }
            
            totalAmount = BigInteger.valueOf(Math.max(0, finalAmount));
        }

        if (totalAmount.compareTo(BigInteger.ZERO) <= 0) return;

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


    private void addAmountToMap(Map<ItemStack, BigInteger> drops, ItemStack item, BigInteger amount) {
        ItemStack base = item.clone();
        base.setAmount(1);
        drops.merge(base, amount, BigInteger::add);
    }

    @Override
    public java.math.BigInteger generateExp(Entity entity, EntityType entityType, java.math.BigInteger stackAmount, Player killer, int vanillaExp) {
        if (entity instanceof Ageable ageable && !ageable.isAdult()) {
            return BigInteger.ZERO;
        }
        LootTable table = (LootTable) getLootTable(entityType);
        
        if (table != null && table.getExpMin() != null && table.getExpMax() != null) {
            int min = table.getExpMin();
            int max = table.getExpMax();
            
            if (min == 0 && max == 0) {
                return BigInteger.ZERO;
            }

            double multiplier = stackAmount.doubleValue();
            if (multiplier > 1.0) {
                // Approximate Sum(Unif(min, max)) for N mobs
                double meanPerMob = (min + max) / 2.0;
                // Variance of Unif(min, max) is ( (max-min+1)^2 - 1 ) / 12 for discrete
                double range = max - min + 1;
                double varPerMob = (Math.pow(range, 2) - 1) / 12.0;
                
                double totalMean = multiplier * meanPerMob;
                double totalStdDev = Math.sqrt(multiplier * varPerMob);
                
                double calculated = totalMean + (random.nextGaussian() * totalStdDev);
                return BigInteger.valueOf(Math.max(0, Math.round(calculated)));
            } else {
                int baseExp = min + (max > min ? random.nextInt(max - min + 1) : 0);
                return BigInteger.valueOf(baseExp);
            }
        }

        if (vanillaExp <= 0) return BigInteger.ZERO;

        // If no override, scale the vanilla amount linearly
        return BigInteger.valueOf(vanillaExp).multiply(stackAmount);
    }

    private LootTable findLootTableById(String id) {
        if (lootTablesConfig != null && lootTablesConfig.getTables() != null) {
            for (LootTable table : lootTablesConfig.getTables()) {
                if (table.getId().equalsIgnoreCase(id)) return table;
            }
        }
        for (LootTable table : runtimeLootTables.values()) {
            if (table.getId().equalsIgnoreCase(id)) return table;
        }
        return null;
    }

    private boolean checkConditions(List<String> conditions, Entity entity, Player killer, boolean playerKilled, boolean playerDamaged, String deathCause) {
        boolean isBaby = (entity instanceof Ageable ageable && !ageable.isAdult());

        // Default behavior: Babies don't drop loot unless explicitly allowed
        boolean hasBabyCondition = false;
        if (conditions != null) {
            for (String cond : conditions) {
                if (cond.equals(DropCondition.IS_BABY.name())) {
                    hasBabyCondition = true;
                    break;
                }
            }
        }

        if (isBaby && !hasBabyCondition) {
            return false;
        }

        if (conditions == null || conditions.isEmpty()) return true;

        for (String cond : conditions) {
            boolean inverted = cond.startsWith("!");
            String actualCond = inverted ? cond.substring(1) : cond;
            
            boolean result = checkSingleCondition(actualCond, entity, killer, playerKilled, playerDamaged, deathCause, isBaby);
            if (inverted) result = !result;
            
            if (!result) return false;
        }
        return true;
    }

    private boolean checkSingleCondition(String cond, Entity entity, Player killer, boolean playerKilled, boolean playerDamaged, String deathCause, boolean isBaby) {
        if (cond.equals(DropCondition.IS_ADULT.name())) {
            return !isBaby;
        }
        if (cond.equals(DropCondition.IS_BABY.name())) {
            return isBaby;
        }

        if (cond.equals("minecraft:killed_by_player")) return playerKilled;
        if (cond.equals(DropCondition.KILLED_BY_PLAYER.name())) return playerKilled;
        if (cond.equals(DropCondition.REQUIRE_PLAYER_DAMAGE.name())) return playerDamaged;
        if (cond.equals(DropCondition.REQUIRE_PLAYER_KILL.name())) return playerKilled;
        
        if (cond.equals(DropCondition.REQUIRE_LOOTING.name())) {
            int looting = (killer != null) ? killer.getInventory().getItemInMainHand().getEnchantmentLevel(getLootingEnchantment()) : 0;
            return looting > 0;
        }

        if (cond.equals(DropCondition.CHARGED_CREEPER.name())) {
            return deathCause != null && deathCause.equals("CHARGED_CREEPER");
        }
        
        if (cond.equals(DropCondition.SKELETON_SHOT.name())) {
            return deathCause != null && (deathCause.equals("SKELETON") || deathCause.equals("WITHER_SKELETON") || deathCause.equals("STRAY"));
        }

        if (cond.equals(DropCondition.KILLED_BY_FROG.name())) {
            return deathCause != null && deathCause.startsWith("FROG");
        }

        if (cond.equals(DropCondition.FROG_WARM.name())) {
            return deathCause != null && deathCause.equals("FROG_WARM");
        }

        if (cond.equals(DropCondition.FROG_COLD.name())) {
            return deathCause != null && deathCause.equals("FROG_COLD");
        }

        if (cond.equals(DropCondition.FROG_TEMPERATE.name())) {
            return deathCause != null && deathCause.equals("FROG_TEMPERATE");
        }

        if (cond.startsWith("SHEEP_COLOR:")) {
            if (!(entity instanceof Sheep sheep)) return false;
            String color = cond.split(":")[1];
            return sheep.getColor().name().equalsIgnoreCase(color);
        }

        if (cond.startsWith("AXOLOTL_VARIANT:")) {
            if (!(entity instanceof Axolotl axolotl)) return false;
            String variant = cond.split(":")[1];
            return axolotl.getVariant().name().equalsIgnoreCase(variant);
        }

        if (cond.startsWith("FROG_VARIANT:")) {
            if (!(CompatibleEntity.FROG.isEntity(entity))) return false;
            String variant = cond.split(":")[1];
            CompatibleFrog frog = new CompatibleFrog(entity);
            return frog.getVariant().toString().equalsIgnoreCase(variant);
        }

        if (cond.startsWith("CAT_TYPE:")) {
            if (entity instanceof Cat cat) {
                String type = cond.split(":")[1];
                try {
                    NamespacedKey catType = (NamespacedKey) cat.getClass().getMethod("getCatType").invoke(cat);
                    return catType != null && catType.getKey().equalsIgnoreCase(type);
                } catch (Exception e) {
                    return cat.getCatType().name().equalsIgnoreCase(type);
                }
            }
            return false;
        }

        if (cond.startsWith("VILLAGER_TYPE:")) {
            String type = cond.split(":")[1];
            if (entity instanceof Villager villager) {
                return villager.getVillagerType().getKey().getKey().equalsIgnoreCase(type);
            } else if (entity instanceof ZombieVillager zv) {
                return zv.getVillagerType().getKey().getKey().equalsIgnoreCase(type);
            }
            return false;
        }

        if (cond.startsWith("VILLAGER_PROFESSION:")) {
            String prof = cond.split(":")[1];
            if (entity instanceof Villager villager) {
                return villager.getProfession().toString().equalsIgnoreCase(prof);
            } else if (entity instanceof ZombieVillager zv) {
                return zv.getVillagerProfession().toString().equalsIgnoreCase(prof);
            }
            return false;
        }

        if (cond.equals(DropCondition.ZOMBIEFIED.name())) {
            return entity instanceof ZombieVillager;
        }

        if (cond.startsWith("MOOSHROOM_VARIANT:")) {
            if (entity instanceof MushroomCow mooshroom) {
                String variant = cond.split(":")[1];
                return mooshroom.getVariant().name().equalsIgnoreCase(variant);
            }
            return false;
        }

        if (cond.startsWith("PARROT_VARIANT:")) {
            if (entity instanceof Parrot parrot) {
                String variant = cond.split(":")[1];
                return parrot.getVariant().name().equalsIgnoreCase(variant);
            }
            return false;
        }

        if (cond.startsWith("PANDA_VARIANT:")) {
            if (entity instanceof Panda panda) {
                String variant = cond.split(":")[1];
                return panda.getMainGene().name().equalsIgnoreCase(variant);
            }
            return false;
        }

        if (cond.startsWith("SPAWN_REASON:")) {
            String reason = cond.split(":")[1];
            String entityReason = entity.getPersistentDataContainer().get(Keys.SPAWN_REASON, PersistentDataType.STRING);
            if (entityReason == null) {
                entityReason = resolveEntitySpawnReason(entity);
            }
            return entityReason != null && entityReason.equalsIgnoreCase(reason);
        }

        if (cond.equals(DropCondition.RAID_CAPTAIN.name())) {
            return (entity instanceof Raider raider) && raider.isPatrolLeader();
        }

        if (cond.equals(DropCondition.ON_FIRE.name())) {
            return entity.getFireTicks() > 0;
        }

        if (cond.equals(DropCondition.KILLED_BY_FIRE_ASPECT.name())) {
            int fireAspect = (killer != null) ? killer.getInventory().getItemInMainHand().getEnchantmentLevel(Enchantment.FIRE_ASPECT) : 0;
            return fireAspect > 0;
        }

        if (cond.equals(DropCondition.SMELTED_LOOT.name())) {
            boolean onFire = entity.getFireTicks() > 0;
            int fireAspect = (killer != null) ? killer.getInventory().getItemInMainHand().getEnchantmentLevel(Enchantment.FIRE_ASPECT) : 0;
            return onFire || fireAspect > 0;
        }

        if (cond.startsWith(DropCondition.VEHICLE.name() + ":")) {
            Entity vehicle = entity.getVehicle();
            if (vehicle == null) return false;
            String type = cond.split(":")[1];
            return vehicle.getType().name().equalsIgnoreCase(type);
        }

        if (cond.startsWith("PDC:")) {
            String[] parts = cond.split(":", 4);
            if (parts.length == 4) {
                try {
                    NamespacedKey key = new NamespacedKey(parts[1], parts[2]);
                    String expected = parts[3];
                    PersistentDataContainer pdc = entity.getPersistentDataContainer();
                    
                    if (pdc.has(key, PersistentDataType.STRING)) {
                        String val = pdc.get(key, PersistentDataType.STRING);
                        if (expected.equalsIgnoreCase(val)) return true;
                    }
                    if (pdc.has(key, PersistentDataType.INTEGER)) {
                        Integer val = pdc.get(key, PersistentDataType.INTEGER);
                        if (String.valueOf(val).equals(expected)) return true;
                    }
                    if (pdc.has(key, PersistentDataType.DOUBLE)) {
                        Double val = pdc.get(key, PersistentDataType.DOUBLE);
                        if (String.valueOf(val).equals(expected)) return true;
                    }
                    if (pdc.has(key, PersistentDataType.BYTE)) {
                        Byte val = pdc.get(key, PersistentDataType.BYTE);
                        String expClean = expected.replace("b", "").replace("B", "");
                        if (String.valueOf(val).equals(expClean)) return true;
                        if (expected.equalsIgnoreCase("true") && val == 1) return true;
                        if (expected.equalsIgnoreCase("false") && val == 0) return true;
                    }
                } catch (Exception ignored) {}
            }
            return false;
        }

        // Unknown condition - return true to avoid breaking things, but it's not ideal
        return true;
    }

    @Override
    public Map<EntityType, Object> getAllLootTables() {
        Map<EntityType, Object> all = new HashMap<>();
        if (lootTablesConfig != null && lootTablesConfig.getTables() != null) {
            for (LootTable table : lootTablesConfig.getTables()) {
                EntityType type = table.getEntityTypeEnum();
                if (type != null) all.put(type, table);
            }
        }
        all.putAll(runtimeLootTables);
        return all;
    }
    @Override
    public void saveLootTables() {
        if (lootTablesConfig != null && lootTablesConfig.getTables() != null) {
            for (LootTable table : lootTablesConfig.getTables()) {
                ConfigurationContainer.getInstance().saveItemObject(table);
            }
        }
    }

    private Material getSmeltedVersion(Material raw) {
        return switch (raw) {
            case BEEF -> Material.COOKED_BEEF;
            case PORKCHOP -> Material.COOKED_PORKCHOP;
            case CHICKEN -> Material.COOKED_CHICKEN;
            case MUTTON -> Material.COOKED_MUTTON;
            case RABBIT -> Material.COOKED_RABBIT;
            case COD -> Material.COOKED_COD;
            case SALMON -> Material.COOKED_SALMON;
            case POTATO -> Material.BAKED_POTATO;
            default -> null;
        };
    }

    private Enchantment getLootingEnchantment() {
        // Get field directly with reflection
        Enchantment looting = null;
        try {
            looting = Enchantment.getByName("LOOTING");
        } catch (Exception e) {
            // Fallback to older name
            try {
                looting = Enchantment.getByName("LOOT_BONUS_MOBS");
            } catch (Exception ignored) {}
        }
        return looting;
    }

    /** Paper {@code LivingEntity#getEntitySpawnReason()}; absent on Spigot API. */
    private static String resolveEntitySpawnReason(Entity entity) {
        try {
            Object reason = entity.getClass().getMethod("getEntitySpawnReason").invoke(entity);
            if (reason instanceof Enum<?> en) {
                return en.name();
            }
            return reason != null ? reason.toString() : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
