package com.songoda.ultimatestacker.loot;

import lombok.Data;
import lombok.NoArgsConstructor;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlId;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Data
@NoArgsConstructor
@YamlItem
public class LootTable implements com.songoda.ultimatestacker.api.modules.loot.LootTable {

    @YamlId
    private String entityType;

    @NewLineAfter
    private List<LootPool> pools = new ArrayList<>();

    @Key("Loot")
    @NewLineAfter
    private Map<String, LootEntry> loot = new LinkedHashMap<>();

    @Key("Exp Min")
    @NewLineAfter
    private Integer expMin;

    @Key("Exp Max")
    @NewLineAfter
    private Integer expMax;

    @Key("Rolls Min")
    @NewLineAfter
    private Integer rollsMin;

    @Key("Rolls Max")
    @NewLineAfter
    private Integer rollsMax;

    public LootTable(String entityType) {
        this.entityType = entityType;
    }

    public LootTable(EntityType entityType) {
        this.entityType = entityType.name();
    }

    private static LootEntry copyEntry(com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry source) {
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
        copy.setConditions(new ArrayList<>(source.getConditions()));
        copy.setChildLootId(source.getChildLootId());
        copy.setChildLoot(source.getChildLoot());
        copy.setGuaranteedChildDrop(source.isGuaranteedChildDrop());
        copy.setMinChildDrops(source.getMinChildDrops());
        copy.setMaxChildDrops(source.getMaxChildDrops());
        copy.setChance(source.getChance());
        copy.setLootingChanceBonus(source.getLootingChanceBonus());
        copy.setOminousBottleAmplifier(source.getOminousBottleAmplifier());
        copy.setMinStackSize(source.getMinStackSize());
        copy.setPerStackScaling(source.isPerStackScaling());
        copy.setShouldSmelt(source.isShouldSmelt());
        copy.setItemStack(source.getItemStack());
        return copy;
    }

    @Override
    public @NotNull String getId() {
        return entityType;
    }

    public void setId(String id) {
        this.entityType = id;
    }

    public @NotNull List<LootEntry> getEntries() {
        List<LootEntry> allEntries = new ArrayList<>();
        if (loot != null && !loot.isEmpty()) {
            allEntries.addAll(loot.values());
        }
        if (pools != null) {
            for (LootPool pool : pools) {
                if (pool != null && pool.getEntries() != null) {
                    allEntries.addAll(pool.getEntries());
                }
            }
        }
        return allEntries;
    }

    public void addEntry(LootEntry entry) {
        String key = entry.getId();
        if (key == null) {
            key = entry.getName() != null ? entry.getName().replace("minecraft:", "") : "entry_" + (loot == null ? 0 : loot.size());
        }
        if (loot == null) {
            loot = new LinkedHashMap<>();
        }

        String baseKey = key;
        int count = 1;
        while (loot.containsKey(key)) {
            key = baseKey + "_" + count++;
        }

        entry.setId(key);
        loot.put(key, entry);
    }

    @Override
    public void addEntry(@NotNull com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry entry) {
        LootEntry lootEntry = entry instanceof LootEntry modelEntry ? modelEntry : copyEntry(entry);
        addEntry(lootEntry);
        entry.setId(lootEntry.getId());
    }

    public void removeEntry(LootEntry entry) {
        if (loot != null) {
            loot.values().remove(entry);
        }
        if (pools != null) {
            for (LootPool pool : pools) {
                pool.getEntries().remove(entry);
            }
        }
    }

    @Override
    public void removeEntry(@NotNull com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry entry) {
        if (loot != null) {
            loot.values().removeIf(existing -> existing == entry || existing.getId() != null && existing.getId().equals(entry.getId()));
        }
        if (pools != null) {
            for (LootPool pool : pools) {
                pool.getEntries().removeIf(existing -> existing == entry || existing.getId() != null && existing.getId().equals(entry.getId()));
            }
        }
    }

    public boolean isEmpty() {
        return (loot == null || loot.isEmpty()) && (pools == null || pools.isEmpty())
                && expMin == null && expMax == null && rollsMin == null && rollsMax == null;
    }

    public EntityType getEntityTypeEnum() {
        try {
            return EntityType.valueOf(entityType.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return null;
        }
    }
}
