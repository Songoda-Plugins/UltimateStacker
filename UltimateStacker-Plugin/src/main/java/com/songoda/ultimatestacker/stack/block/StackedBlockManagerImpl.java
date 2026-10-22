package com.songoda.ultimatestacker.stack.block;

import com.songoda.core.SongodaPlugin;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.hooks.plugin.HookManager;
import com.songoda.core.text.hologram.Hologram;
import com.songoda.core.text.hologram.HologramManager;
import com.songoda.ultimatestacker.api.common.CleanupAction;
import com.songoda.ultimatestacker.api.event.block.BlockStackEvent;
import com.songoda.ultimatestacker.api.modules.stack.block.StackedBlock;
import com.songoda.ultimatestacker.api.modules.stack.block.StackedBlockManager;
import com.songoda.ultimatestacker.config.BlockConfig;
import com.songoda.ultimatestacker.database.entity.BlockStackData;
import com.songoda.ultimatestacker.database.repository.StackedBlockRepository;
import com.songoda.ultimatestacker.stack.ValidatedStackLocation;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

@Component
public class StackedBlockManagerImpl implements StackedBlockManager {

    private final Map<Location, StackedBlockImpl> stackedBlocks = new ConcurrentHashMap<>();
    private final Map<ChunkKey, Set<Location>> blocksByChunk = new ConcurrentHashMap<>();

    @Inject
    private BlockConfig blockConfig;

    @Inject
    private StackedBlockRepository blockRepository;

    private Location normalizeLocation(Location location) {
        return new Location(location.getWorld(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    public void loadLoadedWorlds() {
        if (Bukkit.getWorlds() != null) {
            for (World world : Bukkit.getWorlds()) {
                loadWorld(world);
            }
        }
    }

    public void loadCache() {
        loadLoadedWorlds();
    }

    public void loadWorld(World world) {
        CleanupAction action = blockConfig.getCleanupAction();
        for (BlockStackData data : blockRepository.loadByWorldName(world.getName())) {
            String material = data.getMaterial();
            if (material == null || material.isBlank()) {
                handleInvalidRecord(data, action, "material is missing");
                continue;
            }

            Location location;
            try {
                location = new ValidatedStackLocation(data.getLocation()).toLocation();
            } catch (IllegalArgumentException exception) {
                handleInvalidRecord(data, action, exception.getMessage());
                continue;
            }

            StackedBlockImpl stackedBlock = new StackedBlockImpl(data);
            registerStack(location, stackedBlock);
            if (blockConfig.isHologramEnabled()) {
                Location key = normalizeLocation(location);
                SchedulerUtils.runLocationTask(SongodaPlugin.getInstance(), location, () -> {
                    if (stackedBlocks.get(key) == stackedBlock && blockConfig.isHologramEnabled()) {
                        createHologram(stackedBlock);
                    }
                });
            }
        }
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        loadWorld(event.getWorld());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldUnload(WorldUnloadEvent event) {
        if (!event.isCancelled()) {
            unloadWorld(event.getWorld());
        }
    }

    public void unloadWorld(World world) {
        stackedBlocks.keySet().removeIf(loc -> {
            if (loc.getWorld() != null && loc.getWorld().equals(world)) {
                ChunkKey chunkKey = ChunkKey.of(loc);
                Set<Location> set = blocksByChunk.get(chunkKey);
                if (set != null) {
                    set.remove(loc);
                    if (set.isEmpty()) {
                        blocksByChunk.remove(chunkKey, set);
                    }
                }
                return true;
            }
            return false;
        });
    }

    private void handleInvalidRecord(BlockStackData data, CleanupAction action, String reason) {
        String description = "stacked_blocks record ID " + data.getId() + ": " + reason;
        if (action == CleanupAction.WARN) {
            SongodaPlugin.getInstance().getLogger().warning("Skipping invalid " + description + ". Database record retained.");
        } else if (action == CleanupAction.REMOVE) {
            try {
                blockRepository.delete(data);
                SongodaPlugin.getInstance().getLogger().info("Removed invalid " + description + ".");
            } catch (RuntimeException exception) {
                SongodaPlugin.getInstance().getLogger().log(Level.SEVERE,
                        "Failed to remove invalid " + description + ". Record skipped and retained in the database.", exception);
            }
        }
    }

    private void registerStack(Location location, StackedBlockImpl stackedBlock) {
        Location key = normalizeLocation(location);
        stackedBlocks.put(key, stackedBlock);
        ChunkKey chunkKey = ChunkKey.of(key);
        blocksByChunk.computeIfAbsent(chunkKey, ignored -> ConcurrentHashMap.newKeySet()).add(key);
    }

    private boolean removeStackFromCache(Location location, StackedBlockImpl stackedBlock) {
        Location key = normalizeLocation(location);
        if (!stackedBlocks.remove(key, stackedBlock)) {
            return false;
        }
        ChunkKey chunkKey = ChunkKey.of(key);
        Set<Location> chunkSet = blocksByChunk.get(chunkKey);
        if (chunkSet != null) {
            chunkSet.remove(key);
            if (chunkSet.isEmpty()) {
                blocksByChunk.remove(chunkKey, chunkSet);
            }
        }
        return true;
    }

    private void handleInvalidBlock(StackedBlockImpl stackedBlock, CleanupAction action) {
        String locStr = stackedBlock.getLocation().getWorld().getName() + ", "
                + stackedBlock.getLocation().getBlockX() + ", "
                + stackedBlock.getLocation().getBlockY() + ", "
                + stackedBlock.getLocation().getBlockZ();
        String typeInfo = stackedBlock.getMaterial();

        switch (action) {
            case WARN -> SongodaPlugin.getInstance().getLogger().warning(
                    "[UltimateStacker] Invalid stacked block found at " + locStr
                            + " (Type: " + typeInfo + ", Amount: " + stackedBlock.getAmount() + "). Skipping...");
            case REMOVE -> {
                SongodaPlugin.getInstance().getLogger().info(
                        "[UltimateStacker] Removing invalid stacked block from database: " + locStr
                                + " (Type: " + typeInfo + ", Amount: " + stackedBlock.getAmount() + ")");
                CompletableFuture.runAsync(() -> {
                    try {
                        blockRepository.delete(stackedBlock.getData());
                    } catch (RuntimeException exception) {
                        SongodaPlugin.getInstance().getLogger().log(Level.SEVERE,
                                "Failed to remove invalid stacked block at " + locStr + ".", exception);
                    }
                });
            }
            default -> {
            }
        }
    }

    @Override
    public boolean canStack(@NotNull Material material) {
        return canStack(material.name());
    }

    @Override
    public boolean canStack(@NotNull String material) {
        if (!blockConfig.isEnabled()) {
            return false;
        }
        if (blockConfig.getAllowedBlocks() == null || blockConfig.getAllowedBlocks().isEmpty()) {
            return true;
        }
        return blockConfig.getAllowedBlocks().stream().anyMatch(allowed -> allowed.equalsIgnoreCase(material));
    }

    @Override
    public boolean canStack(Block block, ItemStack itemStack) {
        if (block == null || !SchedulerUtils.isOwnedByCurrentRegion(block) || itemStack == null || itemStack.getType().isAir()) {
            return false;
        }
        String blockIdentity = getBlockIdentity(block);
        return blockIdentity.equals(getItemIdentity(itemStack)) && canStack(blockIdentity);
    }

    @Override
    public @Nullable StackedBlockImpl getStackedBlock(@NotNull Location location) {
        if (location == null || !SchedulerUtils.isOwnedByCurrentRegion(location)) {
            return null;
        }
        Location key = normalizeLocation(location);
        StackedBlockImpl stackedBlock = stackedBlocks.get(key);
        if (stackedBlock == null) {
            return null;
        }

        if (location.getWorld() != null && location.getWorld().isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) {
            Block block = location.getBlock();
            if (!Objects.equals(stackedBlock.getMaterial(), getBlockIdentity(block))) {
                handleInvalidBlock(stackedBlock, blockConfig.getCleanupAction());
                removeStackFromCache(key, stackedBlock);
                if (blockConfig.isHologramEnabled() && stackedBlock.getHologram() != null) {
                    try {
                        HologramManager.removeHologram(stackedBlock.getHologram());
                    } catch (RuntimeException ignored) {
                    }
                }
                return null;
            }
        }

        return stackedBlock;
    }

    @Override
    public @NotNull Collection<StackedBlock> getStackedBlocksInChunk(@NotNull String worldName, int chunkX, int chunkZ) {
        Set<Location> locations = blocksByChunk.get(new ChunkKey(worldName, chunkX, chunkZ));
        if (locations == null || locations.isEmpty()) {
            return List.of();
        }
        return locations.stream()
                .map(stackedBlocks::get)
                .filter(Objects::nonNull)
                .<StackedBlock>map(StackedBlockSnapshot::new)
                .toList();
    }

    public StackedBlockImpl createStack(Location location, Material material, BigInteger amount) {
        return createStack(location, material.name(), amount);
    }

    public StackedBlockImpl createStack(Location location, String material, BigInteger amount) {
        if (location == null || !SchedulerUtils.isOwnedByCurrentRegion(location) || location.getWorld() == null) {
            return null;
        }
        location = new ValidatedStackLocation(location).toLocation();
        StackedBlockImpl stackedBlock = new StackedBlockImpl(location, material, amount);
        if (!fireStackEvent(stackedBlock)) {
            return null;
        }
        try {
            blockRepository.saveAsync(stackedBlock.getData());
        } catch (RuntimeException exception) {
            SongodaPlugin.getInstance().getLogger().log(Level.SEVERE,
                    "Failed to create stacked block at " + location + ".", exception);
            return null;
        }
        registerStack(location, stackedBlock);

        if (blockConfig.isHologramEnabled()) {
            try {
                createHologram(stackedBlock);
            } catch (RuntimeException exception) {
                SongodaPlugin.getInstance().getLogger().log(Level.WARNING,
                        "Failed to create hologram for stacked block at " + location + ".", exception);
            }
        }

        return stackedBlock;
    }

    public boolean removeStack(Location location) {
        if (location == null || !SchedulerUtils.isOwnedByCurrentRegion(location)) {
            return false;
        }
        Location key = normalizeLocation(location);
        StackedBlockImpl stackedBlock = stackedBlocks.get(key);
        if (stackedBlock == null) {
            return true;
        }
        if (!fireStackEvent(stackedBlock)) {
            return false;
        }
        removeStackFromCache(key, stackedBlock);
        CompletableFuture.runAsync(() -> {
            try {
                blockRepository.delete(stackedBlock.getData());
            } catch (RuntimeException exception) {
                SongodaPlugin.getInstance().getLogger().log(Level.SEVERE,
                        "Failed to delete stacked block at " + key + ".", exception);
            }
        });

        if (blockConfig.isHologramEnabled() && stackedBlock.getHologram() != null) {
            try {
                HologramManager.removeHologram(stackedBlock.getHologram());
            } catch (RuntimeException exception) {
                SongodaPlugin.getInstance().getLogger().log(Level.WARNING,
                        "Failed to remove hologram for stacked block at " + key + ".", exception);
            }
        }
        return true;
    }

    public boolean restoreStack(StackedBlockImpl stackedBlock) {
        if (stackedBlock == null) {
            return false;
        }
        Location location = normalizeLocation(stackedBlock.getLocation());
        if (!SchedulerUtils.isOwnedByCurrentRegion(location) || location.getWorld() == null || stackedBlocks.containsKey(location)) {
            return false;
        }
        Block block = location.getBlock();
        if (!Objects.equals(stackedBlock.getMaterial(), getBlockIdentity(block))) {
            return false;
        }
        try {
            blockRepository.saveAsync(stackedBlock.getData());
        } catch (RuntimeException exception) {
            SongodaPlugin.getInstance().getLogger().log(Level.SEVERE,
                    "Failed to restore stacked block at " + location + " after a cancelled break.", exception);
            return false;
        }
        registerStack(location, stackedBlock);
        if (blockConfig.isHologramEnabled()) {
            try {
                createHologram(stackedBlock);
            } catch (RuntimeException exception) {
                SongodaPlugin.getInstance().getLogger().log(Level.WARNING,
                        "Failed to restore hologram for stacked block at " + location + ".", exception);
            }
        }
        return true;
    }

    boolean mergeStack(Location location, String material, BigInteger amount) {
        if (location == null || !SchedulerUtils.isOwnedByCurrentRegion(location)) {
            return false;
        }
        StackedBlockImpl stackedBlock = getStackedBlock(location);
        if (stackedBlock != null && stackedBlock.getMaterial().equals(material)) {
            if (!fireStackEvent(stackedBlock)) {
                return false;
            }
            BigInteger previousAmount = stackedBlock.getAmount();
            stackedBlock.addAmount(amount);
            if (saveAndUpdateHologram(stackedBlock)) {
                return true;
            }
            stackedBlock.setAmount(previousAmount);
            return false;
        }
        return false;
    }

    private boolean fireStackEvent(StackedBlockImpl stackedBlock) {
        BlockStackEvent event = new BlockStackEvent(stackedBlock);
        Bukkit.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    boolean saveAndUpdateHologram(StackedBlockImpl stackedBlock) {
        if (!SchedulerUtils.isOwnedByCurrentRegion(stackedBlock.getLocation())) {
            return false;
        }
        try {
            blockRepository.saveAsync(stackedBlock.getData());
        } catch (RuntimeException exception) {
            SongodaPlugin.getInstance().getLogger().log(Level.SEVERE,
                    "Failed to save stacked block at " + stackedBlock.getLocation() + ".", exception);
            return false;
        }

        if (blockConfig.isHologramEnabled()) {
            try {
                updateHologram(stackedBlock);
            } catch (RuntimeException exception) {
                SongodaPlugin.getInstance().getLogger().log(Level.WARNING,
                        "Failed to update hologram for stacked block at " + stackedBlock.getLocation() + ".", exception);
            }
        }
        return true;
    }

    public boolean handleRightClickStack(Player player, Block block, ItemStack itemInHand) {
        return StackedBlockInteractHandler.handleRightClickStack(player, block, itemInHand, this, blockConfig);
    }

    public String getBlockIdentity(Block block) {
        SchedulerUtils.requireOwnedByCurrentRegion(block, "Stacked block access");
        String customBlockId = HookManager.getCustomBlockId(block);
        return customBlockId == null ? block.getType().name() : customBlockId;
    }

    private String getItemIdentity(ItemStack itemStack) {
        String customBlockId = HookManager.getCustomBlockId(itemStack);
        return customBlockId == null ? itemStack.getType().name() : customBlockId;
    }

    public ItemStack createItemStack(String material, int amount) {
        Material vanillaMaterial = Material.matchMaterial(material);
        if (vanillaMaterial != null) {
            return new ItemStack(vanillaMaterial, amount);
        }
        return HookManager.createCustomBlockItemStack(material, amount);
    }

    public void giveOrDrop(Player player, Block block, ItemStack item) {
        if (!SchedulerUtils.isOwnedByCurrentRegion(player) || !SchedulerUtils.isOwnedByCurrentRegion(block)) {
            return;
        }
        if (!blockConfig.isDropDirectlyToPlayer()) {
            block.getWorld().dropItemNaturally(block.getLocation(), item);
            return;
        }

        for (ItemStack overflow : player.getInventory().addItem(item).values()) {
            block.getWorld().dropItemNaturally(block.getLocation(), overflow);
        }
    }

    public void handleSneakBreak(Player player, Block block) {
        StackedBlockDropHandler.handleSneakBreak(player, block, this, blockConfig);
    }

    @Override
    public boolean isEnabled() {
        return blockConfig.isEnabled();
    }

    public void updateHologram(StackedBlock stackedBlock) {
        StackedBlockHologramHandler.updateHologram(stackedBlock, blockConfig, stackedBlocks);
    }

    public Hologram createHologram(StackedBlockImpl stackedBlock) {
        return StackedBlockHologramHandler.createHologram(stackedBlock, blockConfig, stackedBlocks);
    }

    private record ChunkKey(String worldName, int chunkX, int chunkZ) {
        private static ChunkKey of(Location location) {
            return new ChunkKey(location.getWorld().getName(), Math.floorDiv(location.getBlockX(), 16),
                    Math.floorDiv(location.getBlockZ(), 16));
        }
    }
}
