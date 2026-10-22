package com.songoda.ultimatestacker.stack.entity.task;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntity;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.stack.entity.death.MobEntityStateCopy;
import com.songoda.ultimatestacker.stack.entity.merge.MobStackCandidates;
import com.songoda.ultimatestacker.stack.entity.breed.StackBreedCooldownRegistry;
import com.songoda.ultimatestacker.stack.entity.StackedEntityImpl;
import com.songoda.ultimatestacker.stack.entity.StackedEntityManagerImpl;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerMobEffects;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.Location;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

@Component
public class MobStackTask {

    @Inject
    private MobConfig mobConfig;

    @Inject
    private StackedEntityManagerImpl stackedEntityManager;

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private StackBreedCooldownRegistry stackBreedCooldownRegistry;

    private static void cleanupExpiredBreedNoMergePdc(LivingEntity entity) {
        if (!(entity instanceof Animals)) {
            return;
        }
        var pdc = entity.getPersistentDataContainer();
        if (!pdc.has(Keys.BREED_NO_MERGE_UNTIL, PersistentDataType.LONG)) {
            return;
        }
        Long until = pdc.get(Keys.BREED_NO_MERGE_UNTIL, PersistentDataType.LONG);
        if (until != null && entity.getWorld().getFullTime() >= until) {
            pdc.remove(Keys.BREED_NO_MERGE_UNTIL);
        }
    }

    public void processEntities(Collection<? extends LivingEntity> entities) {
        if (entities.isEmpty()) {
            return;
        }
        long startTime = System.nanoTime();
        Set<UUID> processed = new HashSet<>();
        for (LivingEntity entity : entities) {
            try {
                processEntity(entity, processed);
            } catch (RuntimeException exception) {
                UltimateStacker.getInstance().getLogger().log(Level.SEVERE, "Failed to process a mob stack", exception);
            }
        }
        if (mobConfig.isTaskLogExecutionTime()) {
            long durationNanos = System.nanoTime() - startTime;
            double durationMs = durationNanos / 1_000_000.0;
            LivingEntity firstEntity = entities.iterator().next();
            String worldName = firstEntity.getWorld().getName();
            System.out.printf(Locale.ROOT, "[UltimateStacker] Mob stacking task completed for world '%s' in %.2f ms (%d entities scanned, interval %d ticks, first entity %s)%n",
                    worldName, durationMs, entities.size(), mobConfig.getTaskInterval(), firstEntity.getUniqueId());
        }
    }

    public void processEntity(LivingEntity entity) {
        processEntity(entity, new HashSet<>());
    }

    private void processEntity(LivingEntity entity, Set<UUID> processed) {
        if (!SchedulerUtils.isOwnedByCurrentRegion(entity) || !mobConfig.isEnabled()
                || !entity.isValid() || entity.isDead() || entity.getHealth() <= 0
                || !processed.add(entity.getUniqueId())) {
            return;
        }
        if (mobConfig.isBreedSplitTrackStackCooldowns() && entity instanceof Animals) {
            stackBreedCooldownRegistry.prune(entity.getUniqueId(), entity.getWorld().getFullTime());
        }
        cleanupExpiredBreedNoMergePdc(entity);
        if (mobConfig.isBabyGrowSplitEnabled()) {
            trySplitStackedBabyGrown(entity);
        }
        if (!stackedEntityManager.canStack(entity)) {
            return;
        }
        BigInteger maximum = stackedEntityManager.getMaximumStackSize(entity.getType());
        BigInteger initialAmount = amountOf(entity);
        if (initialAmount.compareTo(maximum) >= 0) {
            if (initialAmount.compareTo(maximum) > 0) {
                splitOverstack(entity, maximum);
            }
            return;
        }

        List<LivingEntity> candidates = new ArrayList<>();
        candidates.add(entity);
        BigInteger total = initialAmount;
        boolean existingStack = total.compareTo(BigInteger.ONE) > 0;
        LivingEntity survivor = entity;
        for (Entity nearby : MobStackCandidates.around(entity, mobConfig)) {
            if (!(nearby instanceof LivingEntity candidate)
                    || candidate == entity
                    || !SchedulerUtils.isOwnedByCurrentRegion(candidate)
                    || processed.contains(candidate.getUniqueId())
                    || !candidate.isValid() || candidate.isDead() || candidate.getHealth() <= 0
                    || candidate.getType() != entity.getType()
                    || !stackedEntityManager.canStack(candidate)
                    || !stackedEntityManager.isSimilar(entity, candidate)) {
                continue;
            }
            BigInteger amount = amountOf(candidate);
            if (amount.compareTo(maximum) >= 0) {
                continue;
            }
            candidates.add(candidate);
            total = total.add(amount);
            existingStack |= amount.compareTo(BigInteger.ONE) > 0;
            survivor = stackedEntityManager.selectSurvivor(survivor, candidate);
            if (total.compareTo(maximum) >= 0) {
                break;
            }
        }
        if (candidates.size() <= 1) {
            return;
        }
        if (!existingStack && total.compareTo(BigInteger.valueOf(Math.max(2, mobConfig.getMinimumStackAmount()))) < 0) {
            return;
        }

        stackedEntityManager.mergeCandidates(survivor, candidates);
        for (LivingEntity candidate : candidates) {
            processed.add(candidate.getUniqueId());
        }
        if (survivor.isValid()) {
            processed.add(survivor.getUniqueId());
        }
    }

    private BigInteger amountOf(LivingEntity entity) {
        String amountStr = entity.getPersistentDataContainer().get(Keys.STACK_AMOUNT, PersistentDataType.STRING);
        if (amountStr == null) {
            return BigInteger.ONE;
        }
        try {
            return new BigInteger(amountStr);
        } catch (NumberFormatException e) {
            return BigInteger.ONE;
        }
    }

    private boolean splitOverstack(LivingEntity entity, BigInteger maximum) {
        StackedEntity stack = stackedEntityManager.getStackedEntity(entity);
        if (stack == null || stack.getAmount().compareTo(maximum) <= 0) {
            return false;
        }
        // Bound entity creation per visit for arbitrary-precision amounts; never discard the remainder.
        for (int splits = 0; splits < 16 && stack.getAmount().compareTo(maximum) > 0; splits++) {
            BigInteger amount = stack.getAmount().subtract(maximum).min(maximum);
            stackedEntityManager.takeAndSpawn(stack, amount, MobStackCandidates.splitLocationWithinEntityChunk(entity));
        }
        return true;
    }

    /**
     * When many babies share one stacked entity and vanilla ages them into one adult, peel one adult off
     * and keep the rest as a baby stack. {@link Keys#STACK_BABY_MARKER} distinguishes this from normal adult stacks.
     */
    private void trySplitStackedBabyGrown(LivingEntity entity) {
        if (!(entity instanceof Ageable ageable)) {
            return;
        }
        var pdc = entity.getPersistentDataContainer();
        if (!ageable.isAdult()) {
            pdc.set(Keys.STACK_BABY_MARKER, PersistentDataType.BYTE, (byte) 1);
            pdc.set(Keys.LAST_STACKED_BABY_AGE, PersistentDataType.INTEGER, ageable.getAge());
            return;
        }

        if (!pdc.has(Keys.STACK_BABY_MARKER, PersistentDataType.BYTE)) {
            if (pdc.has(Keys.LAST_STACKED_BABY_AGE, PersistentDataType.INTEGER)) {
                pdc.remove(Keys.LAST_STACKED_BABY_AGE);
            }
            return;
        }

        StackedEntityImpl stack = (StackedEntityImpl) stackedEntityManager.getStackedEntity(entity);
        if (stack == null || stack.getAmount().compareTo(BigInteger.ONE) <= 0) {
            pdc.remove(Keys.STACK_BABY_MARKER);
            pdc.remove(Keys.LAST_STACKED_BABY_AGE);
            return;
        }

        BigInteger n = stack.getAmount();
        Integer lastAge = pdc.get(Keys.LAST_STACKED_BABY_AGE, PersistentDataType.INTEGER);
        int babyAge = lastAge != null ? lastAge : -24000;
        if (babyAge >= 0) {
            babyAge = -1;
        }

        Byte babyMarker = pdc.get(Keys.STACK_BABY_MARKER, PersistentDataType.BYTE);
        Location loc = MobStackCandidates.splitLocationWithinEntityChunk(entity);
        LivingEntity baby = null;
        boolean wasSkippingStacking = Boolean.TRUE.equals(StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.get());
        try {
            pdc.remove(Keys.STACK_BABY_MARKER);
            pdc.remove(Keys.LAST_STACKED_BABY_AGE);
            stack.removeAmount(n.subtract(BigInteger.ONE));

            StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.set(true);
            baby = (LivingEntity) entity.getWorld().spawnEntity(loc, entity.getType());
            if (!baby.isValid()) {
                throw new IllegalStateException("Failed to spawn the split baby entity");
            }

            MobEntityStateCopy.copyPersistentData(entity, baby);
            MobEntityStateCopy.copyEntityAttributes(entity, baby);
            SpawnerMobEffects.applyIfSpawnerMob(baby, spawnerConfig);
            if (baby instanceof Ageable babyAg) {
                babyAg.setAge(babyAge);
                babyAg.setAgeLock(ageable.getAgeLock());
            }

            baby.getPersistentDataContainer().remove(Keys.STACK_SESSION);
            BigInteger babyStackAmount = n.subtract(BigInteger.ONE);
            stackedEntityManager.createStack(baby, babyStackAmount);
        } catch (RuntimeException | Error exception) {
            if (baby != null) {
                try {
                    baby.remove();
                } catch (RuntimeException cleanupException) {
                    exception.addSuppressed(cleanupException);
                }
            }
            try {
                stack.setAmount(n);
            } catch (RuntimeException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            if (babyMarker != null) {
                pdc.set(Keys.STACK_BABY_MARKER, PersistentDataType.BYTE, babyMarker);
            }
            if (lastAge != null) {
                pdc.set(Keys.LAST_STACKED_BABY_AGE, PersistentDataType.INTEGER, lastAge);
            }
            throw exception;
        } finally {
            StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.set(wasSkippingStacking);
        }

        BigInteger babyStackAmount = n.subtract(BigInteger.ONE);
        entity.getPersistentDataContainer().remove(Keys.LAST_STACKED_BABY_AGE);
        entity.getPersistentDataContainer().remove(Keys.STACK_SESSION);
        stackedEntityManager.updateName(stackedEntityManager.getStackedEntity(baby));
        stackedEntityManager.updateName(stackedEntityManager.getStackedEntity(entity));

        if (mobConfig.isBreedSplitTrackStackCooldowns()) {
            stackBreedCooldownRegistry.splitParentStackForBabyMob(
                    entity.getUniqueId(),
                    baby.getUniqueId(),
                    BigInteger.ONE,
                    babyStackAmount,
                    entity.getWorld().getFullTime());
        }
    }

}
