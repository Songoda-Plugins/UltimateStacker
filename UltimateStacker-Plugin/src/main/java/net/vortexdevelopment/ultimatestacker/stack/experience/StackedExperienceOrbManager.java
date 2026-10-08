package net.vortexdevelopment.ultimatestacker.stack.experience;

import org.bukkit.Location;
import org.bukkit.entity.ExperienceOrb;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface StackedExperienceOrbManager {

    /**
     * Check if experience orb merging is enabled.
     * @return True if enabled.
     */
    boolean isEnabled();

    /**
     * Create or retrieve a StackedExperienceOrb from a Bukkit entity.
     * @param orb The Bukkit ExperienceOrb.
     * @return The StackedExperienceOrb wrapper.
     */
    @NotNull StackedExperienceOrb getStackedOrb(@NotNull ExperienceOrb orb);

    /**
     * Handle the spawning of an experience orb.
     * Tries to merge it with nearby orbs.
     * @param orb The spawned orb.
     */
    void handleOrbSpawn(@NotNull ExperienceOrb orb);

    /**
     * Handle the merging of two experience orbs.
     * @param target The orb keeping the value (the one being merged INTO).
     * @param source The orb being removed (the one merging FROM).
     * @return True if the merge was handled, false otherwise.
     */
    boolean handleOrbMerge(@NotNull ExperienceOrb target, @NotNull ExperienceOrb source);
}
