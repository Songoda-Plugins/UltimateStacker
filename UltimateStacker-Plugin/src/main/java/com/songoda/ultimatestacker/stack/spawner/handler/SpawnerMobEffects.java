package com.songoda.ultimatestacker.stack.spawner.handler;

import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.persistence.PersistentDataType;

/**
 * Applies spawner-mob rules (e.g. disable AI) to living entities that carry {@link Keys#SPAWNER_MOB},
 * including survivors spawned when a stack splits or loses a member - not only the first spawn from
 * {@link com.songoda.ultimatestacker.stack.spawner.listener.SpawnerListener}.
 */
public final class SpawnerMobEffects {

    private SpawnerMobEffects() {
    }

    public static void applyIfSpawnerMob(LivingEntity entity, SpawnerConfig spawnerConfig) {
        if (!spawnerConfig.isEnabled()) {
            return;
        }
        if (!entity.getPersistentDataContainer().has(Keys.SPAWNER_MOB, PersistentDataType.BYTE)) {
            return;
        }
        if ((spawnerConfig.isDisableSpawnedAI() || spawnerConfig.isNerfSpawnerMobs()) && entity instanceof Mob mob) {
            mob.setAware(false);
        }
    }
}
