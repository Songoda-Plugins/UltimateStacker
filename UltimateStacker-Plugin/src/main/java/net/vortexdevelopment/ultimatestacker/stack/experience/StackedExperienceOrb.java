package net.vortexdevelopment.ultimatestacker.stack.experience;

import org.bukkit.entity.ExperienceOrb;
import org.jetbrains.annotations.NotNull;

public interface StackedExperienceOrb {

    /**
     * Get the current experience value of this orb.
     * @return The experience value.
     */
    int getValue();

    /**
     * Set the experience value of this orb.
     * @param value The new experience value.
     */
    void setValue(int value);

    /**
     * Add experience value to this orb.
     * @param value The value to add.
     */
    void addValue(int value);

    /**
     * Get the underlying Bukkit ExperienceOrb entity.
     * @return The ExperienceOrb entity.
     */
    @NotNull ExperienceOrb getEntity();

    /**
     * Check if this orb is full (max value reached).
     * @return True if full, false otherwise.
     */
    boolean isFull();
}
