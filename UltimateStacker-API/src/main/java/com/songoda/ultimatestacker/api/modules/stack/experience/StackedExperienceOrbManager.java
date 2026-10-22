package com.songoda.ultimatestacker.api.modules.stack.experience;

import com.songoda.ultimatestacker.api.common.Module;
import org.bukkit.entity.ExperienceOrb;
import org.jetbrains.annotations.NotNull;

/**
 * Service for querying and merging stacked experience orbs.
 *
 * <p>Methods that access or mutate live orbs are synchronous. On Folia, call them from a region
 * that owns every referenced orb. This service does not schedule cross-region operations.</p>
 */
public interface StackedExperienceOrbManager extends Module {

    /**
     * Creates a stacked-orb view for a Bukkit experience orb.
     *
     * @param orb the Bukkit experience orb
     * @return the stacked-orb view
     * @throws IllegalStateException if the current region does not own the orb
     */
    @NotNull StackedExperienceOrb getStackedOrb(@NotNull ExperienceOrb orb);

    /**
     * Handles the spawning of an experience orb and attempts to merge it with nearby orbs.
     *
     * @param orb the spawned orb
     */
    void handleOrbSpawn(@NotNull ExperienceOrb orb);

    /**
     * Handles the merging of two experience orbs.
     *
     * @param target the orb keeping the value
     * @param source the orb being merged into the target
     * @return {@code true} when custom handling safely took responsibility for the event,
     * including partial or capped merges; {@code false} when the caller should leave the
     * platform merge event uncancelled
     * @apiNote On Folia, call only from a region that owns both orbs. The implementation returns
     * {@code false} without accessing them when either orb is owned by another region.
     */
    boolean handleOrbMerge(@NotNull ExperienceOrb target, @NotNull ExperienceOrb source);
}
