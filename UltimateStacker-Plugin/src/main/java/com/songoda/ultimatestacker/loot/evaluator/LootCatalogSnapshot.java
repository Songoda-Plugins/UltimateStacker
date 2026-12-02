package com.songoda.ultimatestacker.loot.evaluator;

import com.songoda.ultimatestacker.loot.LootTable;
import org.bukkit.entity.EntityType;

import java.util.Map;

public record LootCatalogSnapshot(
        Map<String, LootTable> byId,
        Map<EntityType, LootTable> byType,
        Map<EntityType, LootTable> runtimeByType
) {
    public static final LootCatalogSnapshot EMPTY = new LootCatalogSnapshot(Map.of(), Map.of(), Map.of());
}
