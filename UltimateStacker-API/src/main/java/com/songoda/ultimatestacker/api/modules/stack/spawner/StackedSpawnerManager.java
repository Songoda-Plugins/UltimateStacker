package com.songoda.ultimatestacker.api.modules.stack.spawner;

import com.songoda.ultimatestacker.api.common.Module;
import org.bukkit.Location;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;

/**
 * Service for querying and managing persisted spawner stacks.
 * <p>
 * Methods that access a location, block, block state, or hologram must be called synchronously
 * from the owning region on Folia. On non-Folia servers, call them from the server thread.
 */
public interface StackedSpawnerManager extends Module {

    /**
     * Returns whether the spawner stacking module is enabled.
     *
     * @return {@code true} if enabled
     */
    boolean isEnabled();

    /**
     * Returns the tracked spawner stack at a location, or {@code null} if none exists.
     *
     * @param location location to query; the caller must be on its owning region on Folia
     * @return the stack at the location, or {@code null}
     */
    @Nullable StackedSpawner getStackedSpawner(@Nullable Location location);

    /**
     * Programmatically creates and tracks a spawner stack at a specified location.
     *
     * @param location   location of the spawner block; must be on its owning region on Folia
     * @param entityType entity type spawned by the spawner
     * @param amount     initial stack amount
     * @return the created stack, or null when disabled, amount is non-positive, or a stack already exists
     */
    @Nullable StackedSpawner createStackedSpawner(@NotNull Location location, @NotNull EntityType entityType, @NotNull BigInteger amount);

    /**
     * Applies stored upgrade values to the live spawner state.
     *
     * @param stackedSpawner stack record containing upgrade settings
     * @param spawner        live block state to update; the caller must be on its owning region on Folia
     */
    void applyUpgrades(@NotNull StackedSpawner stackedSpawner, @NotNull CreatureSpawner spawner);

    /**
     * Creates or refreshes the display for a tracked spawner.
     *
     * @param spawner stack whose display should be refreshed; the caller must be on its owning region on Folia
     */
    void updateHologram(@NotNull StackedSpawner spawner);

    /**
     * Removes the display associated with a tracked spawner.
     *
     * @param spawner stack whose display should be removed; the caller must be on its owning region on Folia
     */
    void removeHologram(@NotNull StackedSpawner spawner);

    /**
     * Deletes a spawner stack from tracking and persistence.
     *
     * @param spawner stack to delete; the caller must be on its owning region on Folia
     */
    void deleteStackedSpawner(@NotNull StackedSpawner spawner);
}
