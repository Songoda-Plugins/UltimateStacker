package com.songoda.ultimatestacker.api.modules.stack.experience;

import org.bukkit.entity.ExperienceOrb;
import org.jetbrains.annotations.NotNull;

/**
 * Region-affine view of a live experience orb. On Folia, methods that access or mutate the orb must run on its
 * owning region. Do not retain the returned Bukkit entity and access it from another region or the global scheduler.
 */
public interface StackedExperienceOrb {

    /**
     * Gets the current experience value of this orb.
     *
     * @return the experience value
     */
    int getValue();

    /**
     * Sets the experience value of this orb.
     *
     * @param value the new value
     */
    void setValue(int value);

    /**
     * Adds experience value to this orb.
     *
     * @param value the value to add
     */
    void addValue(int value);

    /**
     * Gets the underlying Bukkit experience orb entity.
     *
     * @return the experience orb entity
     */
    @NotNull ExperienceOrb getEntity();

    /**
     * Checks if this orb has reached its configured maximum value.
     *
     * @return {@code true} if the orb is full
     */
    boolean isFull();
}
