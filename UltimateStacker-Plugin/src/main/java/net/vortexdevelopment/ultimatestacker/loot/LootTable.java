package net.vortexdevelopment.ultimatestacker.loot;

import lombok.Data;
import lombok.NoArgsConstructor;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlId;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@YamlItem
public class LootTable implements net.vortexdevelopment.ultimatestacker.api.modules.loot.LootTable {

    @YamlId
    private String entityType;

    private List<LootPool> pools = new ArrayList<>();

    @Key("Loot")
    private Map<String, LootEntry> loot = new LinkedHashMap<>();

    @Key("Exp Min")
    private Integer expMin;

    @Key("Exp Max")
    private Integer expMax;

    @Key("Rolls Min")
    private Integer rollsMin;

    @Key("Rolls Max")
    private Integer rollsMax;

    public LootTable(String entityType) {
        this.entityType = entityType;
    }

    public LootTable(EntityType entityType) {
        this.entityType = entityType.name();
    }

    @Override
    public String getId() {
        return entityType;
    }

    public void setId(String id) {
        this.entityType = id;
    }

    public List<LootEntry> getEntries() {
        if (loot != null && !loot.isEmpty()) {
            return new ArrayList<>(loot.values());
        }
        List<LootEntry> allEntries = new ArrayList<>();
        if (pools != null) {
            for (LootPool pool : pools) {
                allEntries.addAll(pool.getEntries());
            }
        }
        return allEntries;
    }

    public void addEntry(LootEntry entry) {
        String key = entry.getId();
        if (key == null) {
            key = entry.getName() != null ? entry.getName().replace("minecraft:", "") : "entry_" + (loot == null ? 0 : loot.size());
        }
        if (loot == null) loot = new LinkedHashMap<>();
        
        String baseKey = key;
        int count = 1;
        while (loot.containsKey(key)) {
            key = baseKey + "_" + count++;
        }
        
        entry.setId(key);
        loot.put(key, entry);
    }

    public void removeEntry(LootEntry entry) {
        if (loot != null) loot.values().remove(entry);
        if (pools != null) {
            for (LootPool pool : pools) {
                pool.getEntries().remove(entry);
            }
        }
    }

    public boolean isEmpty() {
        return (loot == null || loot.isEmpty()) && (pools == null || pools.isEmpty()) && expMin == null && expMax == null;
    }

    public EntityType getEntityTypeEnum() {
        try {
            return EntityType.valueOf(entityType.toUpperCase());
        } catch (Exception e) {
            return null;
        }
    }
}
