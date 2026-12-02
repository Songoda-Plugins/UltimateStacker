package com.songoda.ultimatestacker.loot.evaluator;

import com.songoda.core.compatibility.entity.CompatibleEntity;
import com.songoda.core.compatibility.entity.impl.CompatibleFrog;
import com.songoda.ultimatestacker.loot.LootEntry;
import com.songoda.ultimatestacker.loot.LootPool;
import com.songoda.ultimatestacker.loot.LootTable;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Cat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.Panda;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Villager;
import org.bukkit.entity.ZombieVillager;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class LootTableCopier {

    private LootTableCopier() {
    }

    public static String getSpecializedId(Entity entity) {
        if (entity == null) {
            return null;
        }
        if (entity instanceof Sheep sheep) {
            return "sheep/" + sheep.getColor().toString().toLowerCase(Locale.ROOT);
        }
        if (CompatibleEntity.FROG.isEntity(entity)) {
            CompatibleFrog frog = new CompatibleFrog(entity);
            return "frog/" + frog.getVariant().toString().toLowerCase(Locale.ROOT);
        }
        if (entity instanceof Cat cat) {
            try {
                NamespacedKey catType = (NamespacedKey) cat.getClass().getMethod("getCatType").invoke(cat);
                if (catType != null) {
                    return "cat/" + catType.getKey().toLowerCase(Locale.ROOT);
                }
            } catch (Exception e) {
                return "cat/" + cat.getCatType().name().toLowerCase(Locale.ROOT);
            }
        }
        if (entity instanceof Villager villager) {
            return "villager/" + villager.getVillagerType().getKey().getKey().toLowerCase(Locale.ROOT) + "/" + villager.getProfession().toString().toLowerCase(Locale.ROOT);
        }
        if (entity instanceof ZombieVillager zv) {
            return "zombie_villager/" + zv.getVillagerType().getKey().getKey().toLowerCase(Locale.ROOT) + "/" + zv.getVillagerProfession().toString().toLowerCase(Locale.ROOT);
        }
        if (entity instanceof MushroomCow mooshroom) {
            return "mooshroom/" + mooshroom.getVariant().toString().toLowerCase(Locale.ROOT);
        }
        if (entity instanceof Parrot parrot) {
            return "parrot/" + parrot.getVariant().toString().toLowerCase(Locale.ROOT);
        }
        if (entity instanceof Panda panda) {
            return "panda/" + panda.getMainGene().toString().toLowerCase(Locale.ROOT);
        }
        return null;
    }

    public static Material getSmeltedVersion(Material raw) {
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

    public static LootTable copyTable(com.songoda.ultimatestacker.api.modules.loot.LootTable source) {
        return copyTable(source, new IdentityHashMap<>());
    }

    public static LootTable copyTable(com.songoda.ultimatestacker.api.modules.loot.LootTable source,
                                      IdentityHashMap<com.songoda.ultimatestacker.api.modules.loot.LootTable, LootTable> copies) {
        if (source == null) {
            return null;
        }
        LootTable existing = copies.get(source);
        if (existing != null) {
            return existing;
        }

        LootTable copy = new LootTable(source.getId());
        copies.put(source, copy);
        copy.setExpMin(source.getExpMin());
        copy.setExpMax(source.getExpMax());
        copy.setRollsMin(source.getRollsMin());
        copy.setRollsMax(source.getRollsMax());

        if (source instanceof LootTable model) {
            List<LootPool> pools = new ArrayList<>();
            if (model.getPools() != null) {
                for (LootPool pool : model.getPools()) {
                    pools.add(copyPool(pool, copies));
                }
            }
            copy.setPools(pools);

            Map<String, LootEntry> entries = new LinkedHashMap<>();
            if (model.getLoot() != null) {
                model.getLoot().forEach((key, entry) -> entries.put(key, copyEntry(entry, copies)));
            }
            copy.setLoot(entries);
        } else {
            for (com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry entry : source.getEntries()) {
                copy.addEntry(copyEntry(entry, copies));
            }
        }
        return copy;
    }

    public static LootPool copyPool(LootPool source,
                                    IdentityHashMap<com.songoda.ultimatestacker.api.modules.loot.LootTable, LootTable> copies) {
        LootPool copy = new LootPool();
        copy.setRollsMin(source.getRollsMin());
        copy.setRollsMax(source.getRollsMax());
        copy.setBonusRollsMin(source.getBonusRollsMin());
        copy.setBonusRollsMax(source.getBonusRollsMax());
        copy.setChance(source.getChance());
        copy.setLootingChanceBonus(source.getLootingChanceBonus());
        copy.setConditions(source.getConditions() == null ? new ArrayList<>() : new ArrayList<>(source.getConditions()));
        List<LootEntry> entries = new ArrayList<>();
        if (source.getEntries() != null) {
            for (LootEntry entry : source.getEntries()) {
                entries.add(copyEntry(entry, copies));
            }
        }
        copy.setEntries(entries);
        return copy;
    }

    public static LootEntry copyEntry(com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry source,
                                     IdentityHashMap<com.songoda.ultimatestacker.api.modules.loot.LootTable, LootTable> copies) {
        LootEntry copy = new LootEntry();
        copy.setId(source.getId());
        copy.setType(source.getType());
        copy.setName(source.getName());
        copy.setWeight(source.getWeight());
        copy.setQuality(source.getQuality());
        copy.setMinAmount(source.getMinAmount());
        copy.setMaxAmount(source.getMaxAmount());
        copy.setLootingMin(source.getLootingMin());
        copy.setLootingMax(source.getLootingMax());
        copy.setUseVanillaLooting(source.isUseVanillaLooting());
        copy.setConditions(source.getConditions() == null ? new ArrayList<>() : new ArrayList<>(source.getConditions()));
        copy.setChildLootId(source.getChildLootId());
        copy.setGuaranteedChildDrop(source.isGuaranteedChildDrop());
        copy.setMinChildDrops(source.getMinChildDrops());
        copy.setMaxChildDrops(source.getMaxChildDrops());
        copy.setChance(source.getChance());
        copy.setLootingChanceBonus(source.getLootingChanceBonus());
        copy.setOminousBottleAmplifier(source.getOminousBottleAmplifier());
        copy.setMinStackSize(source.getMinStackSize());
        copy.setPerStackScaling(source.isPerStackScaling());
        copy.setShouldSmelt(source.isShouldSmelt());
        if (source.getItemStack() != null) {
            copy.setItemStack(source.getItemStack().clone());
        }
        if (source.getChildLoot() != null) {
            copy.setChildLoot(copyTable(source.getChildLoot(), copies));
        }
        return copy;
    }
}
