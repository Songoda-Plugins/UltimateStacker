package com.songoda.ultimatestacker.api;

import com.songoda.core.vinject.annotation.Api;
import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import com.songoda.ultimatestacker.api.modules.stack.block.StackedBlockManager;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntityManager;
import com.songoda.ultimatestacker.api.modules.stack.experience.StackedExperienceOrbManager;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemManager;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawnerManager;
import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.jetbrains.annotations.Nullable;

/**
 * Static entry point for integrations that need access to UltimateStacker's public services.
 *
 * <p>Service references are populated by dependency injection during plugin startup. A reference
 * may be {@code null} before startup completes or when its module is unavailable.</p>
 */
@Api
public final class UltimateStackerApi {

    /**
     * Returns the service for querying and managing stacked blocks, if available.
     */
    @Inject
    @Nullable
    @Getter
    private static StackedBlockManager blockManager;

    /**
     * Returns the service for querying and managing stacked living entities, if available.
     */
    @Inject
    @Nullable
    @Getter
    private static StackedEntityManager entityManager;

    /**
     * Returns the service for querying and managing dropped item stacks, if available.
     */
    @Inject
    @Nullable
    @Getter
    private static StackedItemManager itemManager;

    /**
     * Returns the service for querying and managing stacked experience orbs, if available.
     */
    @Inject
    @Nullable
    @Getter
    private static StackedExperienceOrbManager experienceOrbManager;

    /**
     * Returns the service for querying and managing spawner stacks, if available.
     */
    @Inject
    @Nullable
    @Getter
    private static StackedSpawnerManager spawnerManager;

    /**
     * Returns the service for configuring and generating stacked entity loot, if available.
     */
    @Inject
    @Nullable
    @Getter
    private static LootManager lootManager;

    private UltimateStackerApi() {
    }
}
