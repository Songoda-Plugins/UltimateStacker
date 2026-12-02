package com.songoda.ultimatestacker.stack;

import com.songoda.core.compatibility.folia.SchedulerTask;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.hooks.internal.ReloadHook;
import com.songoda.core.vinject.annotation.RegisterListener;
import com.songoda.core.vinject.annotation.RegisterReloadHook;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.config.StackerConfig;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.lifecycle.OnDestroy;
import net.vortexdevelopment.vinject.annotation.lifecycle.PostConstruct;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.logging.Level;

@RegisterListener
@RegisterReloadHook
public class StackClearManager implements Listener, ReloadHook {

    private final boolean foliaPlatform = SchedulerUtils.isFolia();
    private final ConcurrentMap<ChunkKey, ChunkLocation> loadedChunks = foliaPlatform ? new ConcurrentHashMap<>() : null;
    private final AtomicLong scanGeneration = new AtomicLong();
    @Inject
    private StackerConfig config;
    private SchedulerTask itemsTask;
    private SchedulerTask entitiesTask;

    @PostConstruct
    public void init() {
        startSchedules();
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        if (foliaPlatform) {
            trackChunk(event.getChunk());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkUnload(ChunkUnloadEvent event) {
        if (foliaPlatform) {
            loadedChunks.remove(ChunkKey.of(event.getChunk()));
        }
    }

    private void trackChunk(Chunk chunk) {
        World world = chunk.getWorld();
        int chunkX = chunk.getX();
        int chunkZ = chunk.getZ();
        ChunkLocation location = new ChunkLocation(world, chunkX, chunkZ);
        loadedChunks.put(ChunkKey.of(world, chunkX, chunkZ), location);
    }

    public void startSchedules() {
        stopSchedules();

        if (config.isRemoveItemsEnabled()) {
            long ticks = parsePeriod(config.getRemoveItemsPeriod());
            if (ticks > 0) {
                itemsTask = SchedulerUtils.runTaskTimer(UltimateStacker.getInstance(), () ->
                        scanLoadedChunks(true, count -> {
                            if (config.isRemoveItemsLog() && count > 0) {
                                UltimateStacker.getInstance().getLogger().info("Removed " + count + " stacked items from the world (Scheduled).");
                            }
                        }), ticks, ticks);
            }
        }

        if (config.isRemoveEntitiesEnabled()) {
            long ticks = parsePeriod(config.getRemoveEntitiesPeriod());
            if (ticks > 0) {
                entitiesTask = SchedulerUtils.runTaskTimer(UltimateStacker.getInstance(), () ->
                        scanLoadedChunks(false, count -> {
                            if (config.isRemoveEntitiesLog() && count > 0) {
                                UltimateStacker.getInstance().getLogger().info("Removed " + count + " stacked entities from the world (Scheduled).");
                            }
                        }), ticks, ticks);
            }
        }
    }

    public void stopSchedules() {
        if (itemsTask != null) {
            SchedulerUtils.cancelTask(itemsTask);
            itemsTask = null;
        }
        if (entitiesTask != null) {
            SchedulerUtils.cancelTask(entitiesTask);
            entitiesTask = null;
        }
    }

    @OnDestroy
    public void onDestroy() {
        scanGeneration.incrementAndGet();
        stopSchedules();
        if (foliaPlatform) {
            loadedChunks.clear();
        }
    }

    public void killItems(IntConsumer completion) {
        scanLoadedChunks(true, completion);
    }

    public void killEntities(IntConsumer completion) {
        scanLoadedChunks(false, completion);
    }

    private void scanLoadedChunks(boolean itemsOnly, IntConsumer completion) {
        if (!foliaPlatform && !Bukkit.isPrimaryThread()) {
            SchedulerUtils.runTask(UltimateStacker.getInstance(), () -> scanLoadedChunks(itemsOnly, completion));
            return;
        }

        long generation = scanGeneration.get();
        CleanupBatch batch = new CleanupBatch(completion, () -> scanGeneration.get() == generation);
        if (foliaPlatform) {
            for (ChunkLocation chunk : loadedChunks.values()) {
                scheduleChunkScan(chunk.world(), chunk.x(), chunk.z(), itemsOnly, generation, batch);
            }
        } else {
            for (World world : Bukkit.getWorlds()) {
                for (Chunk chunk : world.getLoadedChunks()) {
                    scheduleChunkScan(world, chunk.getX(), chunk.getZ(), itemsOnly, generation, batch);
                }
            }
        }
        batch.completeOperation();
    }

    private void scheduleChunkScan(World world, int chunkX, int chunkZ, boolean itemsOnly, long generation, CleanupBatch batch) {
        Location location = new Location(world, chunkX * 16.0 + 8.0, 0.0, chunkZ * 16.0 + 8.0);
        batch.schedule(() -> {
            Runnable scan = () -> batch.runOperation(() -> scanChunk(world, chunkX, chunkZ, itemsOnly, generation, batch));
            if (foliaPlatform) {
                SchedulerUtils.runLocationTask(UltimateStacker.getInstance(), location, scan);
            } else {
                scan.run();
            }
        });
    }

    private void scanChunk(World world, int chunkX, int chunkZ, boolean itemsOnly, long generation, CleanupBatch batch) {
        if (scanGeneration.get() != generation || !world.isChunkLoaded(chunkX, chunkZ)) {
            return;
        }

        for (Entity entity : world.getChunkAt(chunkX, chunkZ).getEntities()) {
            scheduleEntityRemoval(entity, itemsOnly, generation, batch);
        }
    }

    private void scheduleEntityRemoval(Entity entity, boolean itemsOnly, long generation, CleanupBatch batch) {
        batch.schedule(() -> {
            Runnable removal = () -> batch.runOperation(() -> removeIfEligible(entity, itemsOnly, generation, batch));
            if (foliaPlatform) {
                SchedulerUtils.runEntityTask(UltimateStacker.getInstance(), entity, removal, batch::completeOperation);
            } else {
                removal.run();
            }
        });
    }

    private void removeIfEligible(Entity entity, boolean itemsOnly, long generation, CleanupBatch batch) {
        if (scanGeneration.get() == generation
                && (!itemsOnly || entity instanceof Item)
                && entity.getPersistentDataContainer().has(Keys.STACK_AMOUNT, PersistentDataType.STRING)) {
            entity.remove();
            batch.recordRemoval();
        }
    }

    private long parsePeriod(String period) {
        if (period == null || period.isEmpty()) {
            return -1;
        }
        try {
            char unit = period.charAt(period.length() - 1);
            String valueStr = period.substring(0, period.length() - 1);
            long value = Long.parseLong(valueStr);

            return switch (Character.toLowerCase(unit)) {
                case 's' -> Math.multiplyExact(value, 20L);
                case 'm' -> Math.multiplyExact(value, 20L * 60L);
                case 'h' -> Math.multiplyExact(value, 20L * 3600L);
                case 'd' -> Math.multiplyExact(value, 20L * 86400L);
                default -> Long.parseLong(period);
            };
        } catch (NumberFormatException | ArithmeticException e) {
            return -1;
        }
    }

    @Override
    public void onReload() {
        startSchedules();
    }

    private record ChunkLocation(World world, int x, int z) {
    }

    private record ChunkKey(UUID worldId, int x, int z) {

        private static ChunkKey of(Chunk chunk) {
            return of(chunk.getWorld(), chunk.getX(), chunk.getZ());
        }

        private static ChunkKey of(World world, int x, int z) {
            return new ChunkKey(world.getUID(), x, z);
        }
    }

    private static final class CleanupBatch {

        private final IntConsumer completion;
        private final BooleanSupplier isCurrent;
        private final AtomicInteger remaining = new AtomicInteger(1);
        private final AtomicInteger removed = new AtomicInteger();

        private CleanupBatch(IntConsumer completion, BooleanSupplier isCurrent) {
            this.completion = completion;
            this.isCurrent = isCurrent;
        }

        private void schedule(Runnable scheduling) {
            remaining.incrementAndGet();
            try {
                scheduling.run();
            } catch (RuntimeException exception) {
                completeOperation();
            }
        }

        private void runOperation(Runnable operation) {
            try {
                operation.run();
            } catch (RuntimeException exception) {
                UltimateStacker.getInstance().getLogger().log(Level.WARNING,
                        "Failed to clean a stacked entity during a stack cleanup scan.", exception);
            } finally {
                completeOperation();
            }
        }

        private void recordRemoval() {
            removed.incrementAndGet();
        }

        private void completeOperation() {
            if (remaining.decrementAndGet() == 0) {
                if (isCurrent.getAsBoolean()) {
                    completion.accept(removed.get());
                }
            }
        }
    }
}
