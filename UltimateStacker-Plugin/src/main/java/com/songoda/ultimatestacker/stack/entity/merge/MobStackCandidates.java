package com.songoda.ultimatestacker.stack.entity.merge;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.world.RegionEntityQuery;
import com.songoda.ultimatestacker.config.MobConfig;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class MobStackCandidates {

    private static final double DEFAULT_MERGE_RADIUS = 8.0;
    private static final double MAX_MERGE_RADIUS = 128.0;
    private static final int MAX_WHOLE_CHUNK_RADIUS = 8;

    private MobStackCandidates() {
    }

    public static Collection<Entity> around(LivingEntity entity, MobConfig config) {
        if (!SchedulerUtils.isOwnedByCurrentRegion(entity)) {
            return List.of();
        }

        if (!config.isStackWholeChunk()) {
            Double configuredRadius = config.getMergeRadius();
            double radius = configuredRadius == null || !Double.isFinite(configuredRadius)
                    ? DEFAULT_MERGE_RADIUS
                    : Math.max(0.0, Math.min(configuredRadius, MAX_MERGE_RADIUS));
            return around(entity, radius);
        }

        Location center = entity.getLocation();
        int centerX = center.getBlockX() >> 4;
        int centerZ = center.getBlockZ() >> 4;
        boolean blockRadius = "BLOCKS".equalsIgnoreCase(config.getStackWholeChunkRadiusUnit());
        int radius = Math.max(0, Math.min(config.getStackWholeChunkRadius(), blockRadius ? 128 : MAX_WHOLE_CHUNK_RADIUS));
        int minX = blockRadius ? (int) Math.floor(center.getX() - radius) >> 4 : centerX - radius;
        int maxX = blockRadius ? (int) Math.floor(center.getX() + radius) >> 4 : centerX + radius;
        int minZ = blockRadius ? (int) Math.floor(center.getZ() - radius) >> 4 : centerZ - radius;
        int maxZ = blockRadius ? (int) Math.floor(center.getZ() + radius) >> 4 : centerZ + radius;
        Set<Entity> candidates = new LinkedHashSet<>();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (blockRadius && (x != centerX || z != centerZ) && x != minX && x != maxX && z != minZ && z != maxZ) {
                    continue;
                }
                Location chunkLocation = new Location(entity.getWorld(), x * 16.0 + 8.0, center.getY(), z * 16.0 + 8.0);
                if (!SchedulerUtils.isOwnedByCurrentRegion(chunkLocation)) {
                    // A merge mutates both entities through one synchronous manager call. Do
                    // not inspect or merge a foreign-region entity here; cross-region merges
                    // need a separate ownership handoff protocol.
                    continue;
                }
                if (!entity.getWorld().isChunkLoaded(x, z)) {
                    continue;
                }
                Chunk chunk = entity.getWorld().getChunkAt(x, z);
                for (Entity candidate : chunk.getEntities()) {
                    if (candidate != entity && SchedulerUtils.isOwnedByCurrentRegion(candidate)) {
                        candidates.add(candidate);
                    }
                }
            }
        }
        return new ArrayList<>(candidates);
    }

    public static Collection<Entity> around(Entity entity, double radius) {
        return RegionEntityQuery.nearbyOwnedEntities(entity, radius);
    }

    public static Location splitLocationWithinEntityChunk(LivingEntity entity) {
        if (!SchedulerUtils.isOwnedByCurrentRegion(entity)) {
            throw new IllegalStateException("Entity split locations must be calculated on the entity's owning region");
        }

        Location location = entity.getLocation().clone();
        int chunkMinX = location.getBlockX() >> 4 << 4;
        int chunkMinZ = location.getBlockZ() >> 4 << 4;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double x = Math.max(chunkMinX + 0.5, Math.min(chunkMinX + 15.5, location.getX() + random.nextDouble(-0.35, 0.35)));
        double z = Math.max(chunkMinZ + 0.5, Math.min(chunkMinZ + 15.5, location.getZ() + random.nextDouble(-0.35, 0.35)));
        return new Location(location.getWorld(), x, location.getY() + 0.02, z, location.getYaw(), location.getPitch());
    }
}
