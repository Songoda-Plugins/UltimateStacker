package com.songoda.ultimatestacker.api.modules.stack.spawner;

import com.songoda.ultimatestacker.api.common.Stackable;

/**
 * Represents a persisted stack of spawners at a world location.
 * Upgrade getters and setters must be called while the caller owns the spawner's region.
 */
public interface StackedSpawner extends Stackable {

    /**
     * Returns this spawner's spawn-rate multiplier.
     */
    double getSpawnRateMultiplier();

    /**
     * Sets this spawner's spawn-rate multiplier.
     */
    void setSpawnRateMultiplier(double multiplier);

    /**
     * Returns this spawner's nearby-entity limit.
     */
    int getMaxNearbyEntities();

    /**
     * Sets this spawner's nearby-entity limit.
     */
    void setMaxNearbyEntities(int maxNearbyEntities);

    /**
     * Returns this spawner's spawn range.
     */
    int getSpawnRange();

    /**
     * Sets this spawner's spawn range.
     */
    void setSpawnRange(int spawnRange);

    /**
     * Returns the number of entities spawned per spawner activation.
     */
    int getSpawnCount();

    /**
     * Sets the number of entities spawned per spawner activation.
     */
    void setSpawnCount(int spawnCount);
}
