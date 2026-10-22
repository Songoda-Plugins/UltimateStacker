package com.songoda.ultimatestacker.api.modules.stack.block;

import com.songoda.core.text.hologram.HologramDisplay;
import com.songoda.ultimatestacker.api.common.Stackable;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a persisted stack of blocks at a world location.
 */
public interface StackedBlock extends Stackable, HologramDisplay {

    /**
     * Gets the display name of the stacked block.
     *
     * @return The display name.
     */
    @NotNull String getDisplayName();

    /**
     * Returns the vanilla material name or provider-prefixed custom block ID.
     *
     * @return material name or custom block ID in {@code plugin_name:block_id} format
     */
    @NotNull String getMaterial();

    /**
     * Returns whether this stack represents a custom block.
     *
     * @return {@code true} when the stack represents a custom block
     */
    boolean isCustomBlock();

}
