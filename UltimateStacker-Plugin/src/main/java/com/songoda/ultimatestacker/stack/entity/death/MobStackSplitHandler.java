package com.songoda.ultimatestacker.stack.entity.death;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntity;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.stack.entity.StackedEntityImpl;
import com.songoda.ultimatestacker.stack.entity.StackedEntityManagerImpl;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerMobEffects;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;

public final class MobStackSplitHandler {

    private MobStackSplitHandler() {
    }

    public static @NotNull StackedEntity takeAndSpawn(
            @NotNull StackedEntity stackedEntity,
            @NotNull BigInteger amount,
            @NotNull Location location,
            StackedEntityManagerImpl manager,
            SpawnerConfig spawnerConfig,
            MobConfig mobConfig
    ) {
        if (amount.signum() <= 0 || amount.compareTo(stackedEntity.getAmount()) > 0) {
            throw new IllegalArgumentException("Amount must be positive and no greater than the stack amount");
        }

        LivingEntity host = stackedEntity.getHostEntity();
        BigInteger previousAmount = new StackedEntityImpl(host).getAmount();
        if (amount.compareTo(previousAmount) > 0) {
            throw new IllegalArgumentException("Amount exceeds the live entity stack amount");
        }
        if (location.getWorld() == null) {
            throw new IllegalArgumentException("Spawn location must have a world");
        }
        if (!SchedulerUtils.isOwnedByCurrentRegion(location)) {
            throw new IllegalStateException("The destination location must be owned by the current region");
        }

        Class<? extends Entity> entityClass = stackedEntity.getHostEntity().getType().getEntityClass();
        if (entityClass == null) {
            throw new IllegalArgumentException("Entity type cannot be spawned: " + stackedEntity.getHostEntity().getType());
        }

        Entity spawned;
        boolean wasSkippingStacking = Boolean.TRUE.equals(StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.get());
        StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.set(true);
        try {
            spawned = location.getWorld().spawn(location.clone(), entityClass);
        } finally {
            StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.set(wasSkippingStacking);
        }
        if (!(spawned instanceof LivingEntity spawnedEntity)) {
            if (spawned != null) {
                spawned.remove();
            }
            throw new IllegalStateException("Entity type did not spawn a living entity: " + stackedEntity.getHostEntity().getType());
        }

        boolean amountChanged = false;
        try {
            if (!spawnedEntity.isValid()) {
                throw new IllegalStateException("Split entity spawn was cancelled");
            }
            MobEntityStateCopy.copyPersistentData(host, spawnedEntity);
            MobEntityStateCopy.copyEntityAttributes(host, spawnedEntity);
            SpawnerMobEffects.applyIfSpawnerMob(spawnedEntity, spawnerConfig);
            StackedEntity split = manager.createStack(spawnedEntity, amount);
            if (!host.isValid() || !new StackedEntityImpl(host).getAmount().equals(previousAmount)) {
                throw new IllegalStateException("Source stack changed while preparing its split");
            }

            BigInteger remainingAmount = previousAmount.subtract(amount);
            if (remainingAmount.signum() == 0) {
                host.remove();
            } else {
                stackedEntity.setAmount(remainingAmount);
                amountChanged = true;
                if (mobConfig.isDisplayStackInName()) {
                    manager.updateName(stackedEntity);
                }
            }
            return split;
        } catch (Throwable throwable) {
            if (!spawnedEntity.isDead()) {
                spawnedEntity.remove();
            }
            if (amountChanged) {
                stackedEntity.setAmount(previousAmount);
                if (mobConfig.isDisplayStackInName()) {
                    manager.updateName(stackedEntity);
                }
            }
            if (throwable instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new RuntimeException("Failed to split stacked entity", throwable);
        }
    }
}
