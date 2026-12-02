package com.songoda.ultimatestacker.stack.spawner.handler;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawnerManager;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerImpl;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerManagerImpl;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.inventory.ItemStack;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;

public final class SpawnerExplosionHandler {

    private SpawnerExplosionHandler() {
    }

    public static void handleSpawnerExplosion(EntityExplodeEvent event, SpawnerConfig spawnerConfig,
                                             StackedSpawnerManager spawnerService,
                                             StackedSpawnerManagerImpl stackedSpawnerManagerImpl,
                                             SpawnerItemHandler spawnerItemHandler) {
        if (!spawnerConfig.isEnabled()) {
            return;
        }

        boolean preventSpawners = spawnerConfig.isPreventSpawnersFromExploding();
        int dropChance = getExplosionDropChance(event, spawnerConfig);

        for (Block block : new ArrayList<>(event.blockList())) {
            if (!SchedulerUtils.isOwnedByCurrentRegion(block)) {
                // The block type cannot be inspected safely here, so preserve foreign blocks.
                event.blockList().remove(block);
                continue;
            }

            if (block.getType() != Material.SPAWNER) {
                continue;
            }

            if (preventSpawners) {
                event.blockList().remove(block);
                continue;
            }

            if (block.getState() instanceof CreatureSpawner spawner) {
                Location location = block.getLocation();
                StackedSpawner cachedSpawner = spawnerService.getStackedSpawner(location);
                StackedSpawnerImpl stackedSpawner = cachedSpawner instanceof StackedSpawnerImpl impl ? impl : null;
                BigInteger dropAmount = stackedSpawner == null ? BigInteger.ONE : stackedSpawner.getAmount();
                EntityType entityType = spawner.getSpawnedType();
                boolean shouldDrop = ThreadLocalRandom.current().nextInt(100) < dropChance;
                scheduleSpawnerExplosionCleanup(location, stackedSpawner, entityType, dropAmount, shouldDrop, spawnerService, stackedSpawnerManagerImpl, spawnerItemHandler);
            }
        }
    }

    private static void scheduleSpawnerExplosionCleanup(Location location, StackedSpawnerImpl stackedSpawner,
                                                        EntityType entityType, BigInteger dropAmount, boolean shouldDrop,
                                                        StackedSpawnerManager spawnerService,
                                                        StackedSpawnerManagerImpl stackedSpawnerManagerImpl,
                                                        SpawnerItemHandler spawnerItemHandler) {
        Location cleanupLocation = location.clone();
        SchedulerUtils.runLocationTaskLater(UltimateStacker.getInstance(), cleanupLocation, () -> {
            if (!SchedulerUtils.isOwnedByCurrentRegion(cleanupLocation)
                    || cleanupLocation.getWorld() == null
                    || !cleanupLocation.getWorld().isChunkLoaded(cleanupLocation.getBlockX() >> 4,
                    cleanupLocation.getBlockZ() >> 4)) {
                return;
            }

            if (cleanupLocation.getBlock().getType() == Material.SPAWNER) {
                return;
            }

            if (shouldDrop) {
                ItemStack drop = spawnerItemHandler.createSpawnerItem(entityType, dropAmount);
                cleanupLocation.getWorld().dropItemNaturally(cleanupLocation.clone().add(0.5, 0, 0.5), drop);
            }

            if (stackedSpawner != null
                    && spawnerService.getStackedSpawner(cleanupLocation) == stackedSpawner) {
                stackedSpawnerManagerImpl.deleteStackedSpawnerWithRetry(stackedSpawner);
            }
        }, 1L);
    }

    public static int getExplosionDropChance(EntityExplodeEvent event, SpawnerConfig spawnerConfig) {
        if (event.getEntity() instanceof Creeper) {
            return parseChance(spawnerConfig.getCreeperExplosionDropChance());
        }
        if (event.getEntity() instanceof TNTPrimed) {
            return parseChance(spawnerConfig.getTntExplosionDropChance());
        }
        return 100;
    }

    public static int parseChance(String configuredChance) {
        if (configuredChance == null) {
            return 100;
        }
        try {
            return Math.max(0, Math.min(100, Integer.parseInt(configuredChance.replace("%", "").trim())));
        } catch (NumberFormatException ignored) {
            return 100;
        }
    }
}
