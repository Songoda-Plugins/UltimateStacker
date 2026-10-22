package com.songoda.ultimatestacker.loot.gui;

import com.songoda.ultimatestacker.api.modules.loot.LootTable;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import java.util.Locale;

final class LootEditorUtils {
    private LootEditorUtils() {
    }

    static EntityType getEffectiveEntityType(LootTable table, LootTable parentTable) {
        if (table != null) {
            EntityType type = table.getEntityTypeEnum();
            if (type != null) {
                return type;
            }
        }
        if (parentTable != null) {
            return getEffectiveEntityType(parentTable, null);
        }
        return null;
    }

    static String formatEntityTypeName(EntityType entityType) {
        String name = entityType.name().toLowerCase(Locale.ROOT).replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder formatted = new StringBuilder();

        for (String word : words) {
            if (!formatted.isEmpty()) {
                formatted.append(" ");
            }
            formatted.append(word.substring(0, 1).toUpperCase())
                    .append(word.substring(1));
        }

        return formatted.toString();
    }

    static Material getSpawnEggIcon(EntityType type) {
        String name = type.name();
        Material material = Material.getMaterial(name + "_SPAWN_EGG");

        if (material == null) {
            // Try some special cases or fallback
            material = switch (name) {
                case "MUSHROOM_COW" -> Material.MOOSHROOM_SPAWN_EGG; // Mooshroom
                case "SNOWMAN" -> Material.PUMPKIN; // Snow Golem
                case "IRON_GOLEM" -> Material.IRON_BLOCK;
                default -> Material.SPAWNER;
            };
        }

        // Final fallback
        return material;
    }
}
