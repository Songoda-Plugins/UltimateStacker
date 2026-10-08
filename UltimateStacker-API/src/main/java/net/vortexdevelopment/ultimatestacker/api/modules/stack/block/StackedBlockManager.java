package net.vortexdevelopment.ultimatestacker.api.modules.stack.block;

import com.songoda.core.text.hologram.Hologram;
import net.vortexdevelopment.ultimatestacker.api.common.Module;
import org.bukkit.Location;
import org.bukkit.Material;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

public interface StackedBlockManager extends Module {

    /**
     * Checks if the given material can be stacked.
     *
     * @param material The material to check.
     * @return True if the material can be stacked, false otherwise.
     */
    boolean canStack(Material material);

    /**
     * Retrieves the stacked block at the given location.
     *
     * @param location The location to check.
     * @return The stacked block at the location, or null if none exists.
     */
    @Nullable
    StackedBlock getStackedBlock(Location location);

    /**
     * Returns an immutable snapshot of the stacks in one chunk.
     *
     * <p>The returned stack objects must only be read by the caller and are
     * intended for integrations such as island-level scanners.</p>
     *
     * @param worldName world name
     * @param chunkX chunk X coordinate
     * @param chunkZ chunk Z coordinate
     * @return stacks currently registered in the chunk
     */
    Collection<StackedBlock> getStackedBlocksInChunk(String worldName, int chunkX, int chunkZ);
}
