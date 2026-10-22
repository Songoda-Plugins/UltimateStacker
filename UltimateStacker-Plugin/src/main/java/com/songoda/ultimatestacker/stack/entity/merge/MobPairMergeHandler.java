package com.songoda.ultimatestacker.stack.entity.merge;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.event.entity.MobStackEvent;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.stack.entity.StackedEntityImpl;
import com.songoda.ultimatestacker.stack.entity.StackedEntityManagerImpl;
import com.songoda.ultimatestacker.stack.entity.breed.StackBreedCooldownRegistry;
import com.songoda.ultimatestacker.stack.entity.display.MobNameDisplayHandler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigInteger;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class MobPairMergeHandler {

    private MobPairMergeHandler() {
    }

    public static boolean mergeStack(
            LivingEntity targetEntity,
            LivingEntity sourceEntity,
            StackedEntityManagerImpl manager,
            MobConfig mobConfig,
            StackBreedCooldownRegistry stackBreedCooldownRegistry,
            ThreadLocal<Set<UUID>> mergingEntities
    ) {
        if (targetEntity == null || sourceEntity == null) {
            return false;
        }
        UUID targetId = targetEntity.getUniqueId();
        UUID sourceId = sourceEntity.getUniqueId();
        if (targetId.equals(sourceId) || !targetEntity.getWorld().equals(sourceEntity.getWorld())) {
            return false;
        }
        Set<UUID> merging = mergingEntities.get();
        if (merging != null && (merging.contains(targetId) || merging.contains(sourceId))) {
            return false;
        }
        if (merging == null) {
            merging = new HashSet<>();
            mergingEntities.set(merging);
        }
        merging.add(targetId);
        merging.add(sourceId);
        try {
            return mergeOwnedStacks(targetEntity, sourceEntity, manager, mobConfig, stackBreedCooldownRegistry);
        } finally {
            merging.remove(targetId);
            merging.remove(sourceId);
            if (merging.isEmpty()) {
                mergingEntities.remove();
            }
        }
    }

    private static boolean mergeOwnedStacks(
            LivingEntity targetEntity,
            LivingEntity sourceEntity,
            StackedEntityManagerImpl manager,
            MobConfig mobConfig,
            StackBreedCooldownRegistry stackBreedCooldownRegistry
    ) {
        if (!manager.canStack(targetEntity) || !manager.canStack(sourceEntity) || !manager.isSimilar(targetEntity, sourceEntity)) {
            return false;
        }
        StackedEntityImpl targetStack = new StackedEntityImpl(targetEntity);
        StackedEntityImpl sourceStack = new StackedEntityImpl(sourceEntity);
        BigInteger targetAmount = targetStack.getAmount();
        BigInteger sourceAmount = sourceStack.getAmount();
        BigInteger max = manager.getMaximumStackSize(targetEntity.getType());
        if (targetAmount.compareTo(max) >= 0 || manager.exceedsChunkStackLimit(targetEntity, targetAmount, sourceAmount)) {
            return false;
        }

        String targetData = targetEntity.getPersistentDataContainer().get(Keys.STACK_AMOUNT, PersistentDataType.STRING);
        String sourceData = sourceEntity.getPersistentDataContainer().get(Keys.STACK_AMOUNT, PersistentDataType.STRING);
        Location targetLocation = targetEntity.getLocation().clone();
        Location sourceLocation = sourceEntity.getLocation().clone();
        MobStackEvent event = new MobStackEvent(targetStack);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()
                || !SchedulerUtils.isOwnedByCurrentRegion(targetEntity)
                || !SchedulerUtils.isOwnedByCurrentRegion(sourceEntity)) {
            return false;
        }
        if (!manager.canStack(targetEntity) || !manager.canStack(sourceEntity) || !manager.isSimilar(targetEntity, sourceEntity)
                || !targetLocation.equals(targetEntity.getLocation()) || !sourceLocation.equals(sourceEntity.getLocation())
                || !Objects.equals(targetData, targetEntity.getPersistentDataContainer().get(Keys.STACK_AMOUNT, PersistentDataType.STRING))
                || !Objects.equals(sourceData, sourceEntity.getPersistentDataContainer().get(Keys.STACK_AMOUNT, PersistentDataType.STRING))
                || !max.equals(manager.getMaximumStackSize(targetEntity.getType()))
                || manager.exceedsChunkStackLimit(targetEntity, targetAmount, sourceAmount)) {
            return false;
        }

        targetStack = new StackedEntityImpl(targetEntity);
        sourceStack = new StackedEntityImpl(sourceEntity);
        BigInteger transfer = sourceAmount.min(max.subtract(targetAmount));
        BigInteger remainder = sourceAmount.subtract(transfer);
        boolean sourceWasBreedProduct = sourceEntity.getPersistentDataContainer().has(Keys.BREED_SPLIT_PRODUCT, PersistentDataType.BYTE);
        UUID sourceId = sourceEntity.getUniqueId();
        targetStack.setAmount(targetAmount.add(transfer));
        if (remainder.signum() > 0) {
            sourceStack.setAmount(remainder);
            sourceEntity.getPersistentDataContainer().remove(Keys.STACK_SESSION);
        } else {
            sourceEntity.remove();
        }
        targetEntity.getPersistentDataContainer().remove(Keys.STACK_SESSION);
        if (mobConfig.isDisplayStackInName()) {
            manager.updateName(targetStack);
            if (remainder.signum() > 0) {
                manager.updateName(sourceStack);
            }
        }
        if (mobConfig.isBreedSplitTrackStackCooldowns()) {
            long now = targetEntity.getWorld().getFullTime();
            if (remainder.signum() > 0) {
                stackBreedCooldownRegistry.onPartialMerge(targetEntity.getUniqueId(), sourceId, targetStack.getAmount(), remainder, now);
            } else {
                stackBreedCooldownRegistry.onFullMerge(targetEntity.getUniqueId(), sourceId, targetStack.getAmount(), now);
                if (sourceWasBreedProduct) {
                    manager.applyBreedSplitProductMerged(targetEntity, now);
                }
            }
        }
        return true;
    }
}
