package com.songoda.ultimatestacker.stack.entity.merge;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.hooks.MobStackingHooks;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.event.entity.MobStackEvent;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntity;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.config.MobsConfig;
import com.songoda.ultimatestacker.stack.entity.StackedEntityImpl;
import com.songoda.ultimatestacker.stack.entity.StackedEntityManagerImpl;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public final class PreSpawnStackHandler {

    private PreSpawnStackHandler() {
    }

    public static boolean canSpawningEntityStack(@NotNull LivingEntity entity, MobConfig mobConfig, MobsConfig mobsConfig, StackedEntityManagerImpl manager) {
        if (entity.isDead() || entity.getHealth() <= 0
                || entity instanceof HumanEntity || entity instanceof ArmorStand || entity instanceof EnderDragon) {
            return false;
        }
        if (!manager.isEntityTypeEnabledForStacking(entity.getType())) {
            return false;
        }

        PersistentDataContainer data = entity.getPersistentDataContainer();
        if (!mobConfig.isStackCustomNamed()
                && (data.has(Keys.CUSTOM_NAMED, PersistentDataType.BYTE)
                || entity.customName() != null && !data.has(Keys.STACK_AMOUNT, PersistentDataType.STRING))) {
            return false;
        }

        if (mobConfig.isWorldDisabled(entity.getWorld().getName())) {
            return false;
        }
        if (!MobStackingHooks.canStack(entity, mobConfig.getEnabledCustomEntityPlugins(), mobConfig.getBlacklistedCustomEntities())) {
            return false;
        }

        List<String> stackReasons = mobConfig.getStackReasons();
        boolean externalSpawner = entity.hasMetadata("ESData") && !entity.getMetadata("ESData").isEmpty();
        if (!mobConfig.isStackOnlyFromSpawners() && stackReasons != null && !stackReasons.isEmpty()) {
            String spawnReason = entity.getPersistentDataContainer().get(Keys.SPAWN_REASON, PersistentDataType.STRING);
            boolean spawnerMob = entity.getPersistentDataContainer().has(Keys.SPAWNER_MOB, PersistentDataType.BYTE);
            boolean allowedReason = spawnReason != null && stackReasons.stream().anyMatch(reason -> reason.equalsIgnoreCase(spawnReason));
            if (!allowedReason && !spawnerMob && !externalSpawner) {
                return false;
            }
        }

        if (mobConfig.isStackOnlyFromSpawners()) {
            if (!externalSpawner && !entity.getPersistentDataContainer().has(Keys.SPAWNER_MOB, PersistentDataType.BYTE) &&
                    !entity.getPersistentDataContainer().has(Keys.INITIAL_STACK, PersistentDataType.STRING)) {
                return false;
            }
        }

        if (hasIgnoredPdcKey(data, mobConfig)) {
            return false;
        }

        return true;
    }

    public static boolean hasIgnoredPdcKey(PersistentDataContainer data, MobConfig mobConfig) {
        Set<NamespacedKey> ignoredKeys = mobConfig.getValidatedIgnoredPdcKeys();
        if (ignoredKeys == null || ignoredKeys.isEmpty()) {
            return false;
        }
        for (NamespacedKey key : ignoredKeys) {
            if (data.has(key, PersistentDataType.BYTE)
                    || data.has(key, PersistentDataType.STRING)
                    || data.has(key, PersistentDataType.INTEGER)
                    || data.has(key, PersistentDataType.LONG)
                    || data.has(key, PersistentDataType.DOUBLE)
                    || data.has(key, PersistentDataType.TAG_CONTAINER)) {
                return true;
            }
        }
        return false;
    }

    public static boolean tryPreStackSpawn(
            @NotNull LivingEntity spawningEntity,
            @NotNull StackedEntityManagerImpl manager,
            @NotNull MobConfig mobConfig
    ) {
        if (Boolean.TRUE.equals(StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.get()) || !mobConfig.isEnabled() || !mobConfig.isInstantStacking()) {
            return false;
        }
        if (mobConfig.isWorldDisabled(spawningEntity.getWorld().getName())) {
            return false;
        }
        if (!manager.canSpawningEntityStack(spawningEntity)) {
            return false;
        }

        BigInteger incomingAmount = BigInteger.ONE;
        if (spawningEntity.getPersistentDataContainer().has(Keys.INITIAL_STACK, PersistentDataType.STRING)) {
            String configuredAmount = spawningEntity.getPersistentDataContainer().get(Keys.INITIAL_STACK, PersistentDataType.STRING);
            try {
                BigInteger parsedAmount = new BigInteger(configuredAmount);
                if (parsedAmount.signum() > 0) {
                    incomingAmount = parsedAmount;
                }
            } catch (NumberFormatException ignored) {
            }
        }

        EntityType type = spawningEntity.getType();
        BigInteger maximum = manager.getMaximumStackSize(type);
        Location loc = spawningEntity.getLocation();
        Collection<Entity> nearbyEntities;
        if (mobConfig.isStackWholeChunk()) {
            nearbyEntities = MobStackCandidates.around(spawningEntity, mobConfig);
        } else {
            Double configuredRadius = mobConfig.getMergeRadius();
            double radius = configuredRadius == null || !Double.isFinite(configuredRadius)
                    ? 8.0
                    : Math.max(0.0, Math.min(configuredRadius, 128.0));
            nearbyEntities = loc.getWorld() != null
                    ? loc.getWorld().getNearbyEntities(loc, radius, radius, radius, e -> e instanceof LivingEntity && e.getType() == type && e != spawningEntity)
                    : null;
            if (nearbyEntities == null) {
                nearbyEntities = MobStackCandidates.around(spawningEntity, mobConfig);
            }
        }
        if (nearbyEntities == null || nearbyEntities.isEmpty()) {
            return false;
        }

        LivingEntity bestActiveStack = null;
        BigInteger bestActiveStackAmount = BigInteger.ZERO;
        boolean bestActiveStackIsStacked = false;

        LivingEntity bestUnstackedCandidate = null;

        for (Entity nearby : nearbyEntities) {
            if (nearby == spawningEntity || !(nearby instanceof LivingEntity target)
                    || target.getType() != type
                    || !target.isValid() || target.isDead() || target.getHealth() <= 0
                    || !SchedulerUtils.isOwnedByCurrentRegion(target)) {
                continue;
            }

            PersistentDataContainer targetData = target.getPersistentDataContainer();
            String rawTargetAmount = targetData.get(Keys.STACK_AMOUNT, PersistentDataType.STRING);
            BigInteger targetAmount = BigInteger.ONE;
            boolean isStacked = false;
            if (rawTargetAmount != null) {
                try {
                    targetAmount = new BigInteger(rawTargetAmount);
                    isStacked = true;
                } catch (NumberFormatException ignored) {
                }
            }

            // Quick capacity check: if this stack is full, skip immediately!
            BigInteger available = maximum.subtract(targetAmount);
            if (available.compareTo(incomingAmount) < 0) {
                continue;
            }

            // Surface only check
            if (mobConfig.isStackOnSurfaceOnly() && !manager.canFly(target) && target.getType() != EntityType.SHULKER
                    && !manager.isOnGroundOrSurface(target)) {
                continue;
            }

            // Breed cooldown check
            Long breedNoMergeUntil = targetData.get(Keys.BREED_NO_MERGE_UNTIL, PersistentDataType.LONG);
            if (breedNoMergeUntil != null && breedNoMergeUntil > 0 && target.getWorld().getFullTime() < breedNoMergeUntil) {
                continue;
            }

            // If not already an active stack, run full canStack checks
            if (!isStacked && !manager.canStack(target)) {
                continue;
            }

            if (!manager.isSimilar(target, spawningEntity)) {
                continue;
            }

            BigInteger newTotal = targetAmount.add(incomingAmount);
            if (targetAmount.equals(BigInteger.ONE) && newTotal.compareTo(BigInteger.valueOf(Math.max(2, mobConfig.getMinimumStackAmount()))) < 0) {
                continue;
            }

            if (manager.exceedsChunkStackLimit(target, targetAmount, incomingAmount)) {
                continue;
            }

            // Prefer an active stack that already has count > 1 so it fills up to max
            if (isStacked && targetAmount.compareTo(BigInteger.ONE) > 0) {
                if (targetAmount.compareTo(bestActiveStackAmount) > 0) {
                    bestActiveStack = target;
                    bestActiveStackAmount = targetAmount;
                    bestActiveStackIsStacked = true;
                }
            } else if (bestUnstackedCandidate == null) {
                bestUnstackedCandidate = target;
            }
        }

        LivingEntity chosenTarget = bestActiveStack != null ? bestActiveStack : bestUnstackedCandidate;
        if (chosenTarget == null) {
            return false;
        }

        boolean isStacked = chosenTarget == bestActiveStack ? bestActiveStackIsStacked : chosenTarget.getPersistentDataContainer().has(Keys.STACK_AMOUNT, PersistentDataType.STRING);
        BigInteger targetAmount = BigInteger.ONE;
        String rawTargetAmount = chosenTarget.getPersistentDataContainer().get(Keys.STACK_AMOUNT, PersistentDataType.STRING);
        if (rawTargetAmount != null) {
            try {
                targetAmount = new BigInteger(rawTargetAmount);
            } catch (NumberFormatException ignored) {
            }
        }

        StackedEntity targetStack = isStacked ? new StackedEntityImpl(chosenTarget) : manager.createStack(chosenTarget, targetAmount);

        MobStackEvent event = new MobStackEvent(targetStack);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled() || !SchedulerUtils.isOwnedByCurrentRegion(chosenTarget) || !chosenTarget.isValid() || chosenTarget.isDead()) {
            return false;
        }

        BigInteger newTotal = targetAmount.add(incomingAmount);
        targetStack.setAmount(newTotal);
        chosenTarget.getPersistentDataContainer().remove(Keys.STACK_SESSION);
        manager.updateNameThrottled(targetStack);
        return true;
    }
}
