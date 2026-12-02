package com.songoda.ultimatestacker.stack.spawner.handler;

import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.hologram.Hologram;
import com.songoda.core.text.hologram.HologramManager;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.config.MobsConfig;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.config.SpawnerTypeSetting;
import com.songoda.ultimatestacker.config.SpawnerTypesConfig;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerImpl;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;

public final class SpawnerHologramHandler {

    private SpawnerHologramHandler() {
    }

    public static void updateHologram(
            StackedSpawnerImpl spawner,
            SpawnerConfig spawnerConfig,
            SpawnerTypesConfig spawnerTypesConfig,
            MobsConfig mobsConfig
    ) {
        if (!spawnerConfig.isHologramsEnabled()) {
            return;
        }
        if (!spawner.getLocation().getChunk().isLoaded()) {
            return;
        }

        Location spawnerLocation = spawner.getLocation();
        String id = "spawner_" + spawnerLocation.getWorld().getUID() + "_" + spawnerLocation.getBlockX()
                + "_" + spawnerLocation.getBlockY() + "_" + spawnerLocation.getBlockZ();
        Hologram hologram = HologramManager.getHologram(id);

        if (hologram == null) {
            Location loc = spawnerLocation.add(0.5, 1.2, 0.5);
            hologram = new Hologram(id, loc);

            // Register placeholders
            hologram.registerPlaceholder(() -> new MiniMessagePlaceholder("amount", spawner.getAmount().toString()), 20L);
            hologram.registerPlaceholder(() -> {
                EntityType entityType = spawner.getEntityType();

                Object typeValue = "Unknown";
                if (entityType != null) {
                    SpawnerTypeSetting setting = spawnerTypesConfig.getSettings(entityType);
                    if (setting != null && setting.getDisplayName() != null && !setting.getDisplayName().isBlank()) {
                        typeValue = setting.getDisplayName();
                    } else {
                        typeValue = mobsConfig.getDisplayNameComponent(entityType, spawnerConfig.isAutoTranslateNames());
                    }
                } else if (spawner.getCustomEntityType() != null) {
                    typeValue = spawner.getCustomEntityType();
                }

                return typeValue instanceof Component comp ?
                        new MiniMessagePlaceholder("type", comp) :
                        new MiniMessagePlaceholder("type", (String) typeValue);
            }, 0L);

            HologramManager.createHologram(hologram);
        }

        hologram.setLines(Lang.replaceStaticPlaceholders(new ArrayList<>(spawnerConfig.getHologramFormat())));
    }

    public static void removeHologram(StackedSpawnerImpl spawner) {
        Location location = spawner.getLocation();
        String id = "spawner_" + location.getWorld().getUID() + "_" + location.getBlockX()
                + "_" + location.getBlockY() + "_" + location.getBlockZ();
        Hologram hologram = HologramManager.getHologram(id);
        if (hologram != null) {
            HologramManager.removeHologram(hologram);
        }
    }
}
