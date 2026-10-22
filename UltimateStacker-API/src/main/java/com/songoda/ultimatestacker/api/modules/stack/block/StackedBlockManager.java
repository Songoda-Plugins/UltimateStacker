package com.songoda.ultimatestacker.api.modules.stack.block;

import com.songoda.ultimatestacker.api.common.Module;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

/**
 * Service for querying and managing persisted stacks of blocks.
 *
 * <p>Methods that access a live block or location are synchronous and must be called from the
 * Paper main thread or the Folia region that owns the referenced block or location. This service
 * does not schedule cross-region calls; unsafe requests are rejected.</p>
 */
public interface StackedBlockManager extends Module {

    /**
     * Checks if the given material can be stacked.
     *
     * @param material material to check
     * @return {@code true} if the material is eligible for stacking
     */
    boolean canStack(@NotNull Material material);

    /**
     * Checks whether a vanilla material name or provider-prefixed custom block ID can be stacked.
     *
     * @param material material name or custom block ID
     * @return {@code true} when the block type is eligible for stacking
     */
    boolean canStack(@NotNull String material);

    /**
     * Checks whether the held item is eligible for stacking with the target block.
     *
     * @param block     target block, or {@code null}
     * @param itemStack held item, or {@code null}
     * @return {@code true} when the item represents the same stackable block type
     * @apiNote Returns {@code false} when the current region does not own the block.
     */
    boolean canStack(@Nullable Block block, @Nullable ItemStack itemStack);

    /**
     * Retrieves the stacked block at the given location.
     *
     * @param location location to query
     * @return the stack at the location, or {@code null} if none exists or the current region does
     * not own the location
     */
    @Nullable
    StackedBlock getStackedBlock(@NotNull Location location);

    /**
     * Returns an immutable snapshot of the stacks in one chunk.
     *
     * <p>Each returned object is an immutable value snapshot intended for integrations such as
     * island-level scanners. Its location and amount reflect the values when this method ran;
     * later changes to the live stack are not reflected. Mutating a returned object throws
     * {@link UnsupportedOperationException}, and its hologram is {@code null}.</p>
     *
     * <p>This is a cache-only query and may be called from any region. It does not inspect live
     * block state.</p>
     *
     * @param worldName name of the world containing the chunk
     * @param chunkX    chunk X coordinate
     * @param chunkZ    chunk Z coordinate
     * @return an immutable snapshot of stacks currently registered in the chunk
     */
    @NotNull Collection<StackedBlock> getStackedBlocksInChunk(@NotNull String worldName, int chunkX, int chunkZ);
}
