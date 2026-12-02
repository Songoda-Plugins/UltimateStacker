package com.songoda.ultimatestacker.stack.block;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.hologram.Hologram;
import com.songoda.core.text.hologram.HologramManager;
import com.songoda.ultimatestacker.api.modules.stack.block.StackedBlock;
import com.songoda.ultimatestacker.config.BlockConfig;

import java.util.Map;
import org.bukkit.Location;
import org.bukkit.World;

public final class StackedBlockHologramHandler {

    private StackedBlockHologramHandler() {
    }

    public static void updateHologram(StackedBlock stackedBlock, BlockConfig blockConfig, Map<Location, StackedBlockImpl> stackedBlocks) {
        if (stackedBlock == null || !SchedulerUtils.isOwnedByCurrentRegion(stackedBlock.getLocation())) {
            return;
        }
        Hologram hologram = stackedBlock.getHologram();
        if (hologram == null) {
            createHologram((StackedBlockImpl) stackedBlock, blockConfig, stackedBlocks);
        } else {
            hologram.updatePlaceholders(true);
        }
    }

    public static Hologram createHologram(StackedBlockImpl stackedBlock, BlockConfig blockConfig, Map<Location, StackedBlockImpl> stackedBlocks) {
        if (stackedBlock == null || !SchedulerUtils.isOwnedByCurrentRegion(stackedBlock.getLocation())) {
            throw new IllegalStateException("The current region does not own this stacked block location.");
        }
        if (stackedBlocks.get(stackedBlock.getLocation()) != stackedBlock) {
            throw new IllegalStateException("Cannot create a hologram for an unregistered stacked block.");
        }
        Hologram existingHologram = stackedBlock.getHologram();
        if (existingHologram != null) {
            HologramManager.removeHologram(existingHologram);
        }

        Location location = stackedBlock.getLocation();
        World world = location.getWorld();
        String hologramId = "block_" + world.getUID() + "_" + location.getBlockX() + "_"
                + location.getBlockY() + "_" + location.getBlockZ();
        Hologram hologram = new Hologram(hologramId, location.add(0.5, 1.0, 0.5), blockConfig.getHologramFormat());
        hologram.registerPlaceholder(() -> new MiniMessagePlaceholder("amount", stackedBlock.getAmount().toString()), 0);
        hologram.registerPlaceholder(() -> new MiniMessagePlaceholder("block-name", stackedBlock.getDisplayName()), 0);

        HologramManager.createHologram(hologram);
        stackedBlock.setHologram(hologram);
        hologram.updatePlaceholders(true);

        return hologram;
    }
}
