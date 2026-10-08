package net.vortexdevelopment.ultimatestacker.stack.entity;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In-memory breed cooldown slots per stack entity: each entry is world-full-time when an animal
 * in that stack may breed again after being merged back from a breed-split. The stacking task prunes
 * expired entries.
 */
@net.vortexdevelopment.vinject.annotation.component.Component
public class StackBreedCooldownRegistry {

    private final ConcurrentHashMap<UUID, ArrayDeque<Long>> cooldowns = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, AtomicInteger> mergedBackCounts = new ConcurrentHashMap<>();

    public void clear(UUID entityId) {
        cooldowns.remove(entityId);
        mergedBackCounts.remove(entityId);
    }

    public void prune(UUID entityId, long worldFullTime) {
        ArrayDeque<Long> d = cooldowns.get(entityId);
        if (d == null) {
            return;
        }
        d.removeIf(expiry -> expiry <= worldFullTime);
        if (d.isEmpty()) {
            cooldowns.remove(entityId, d);
        }
    }

    /**
     * Prune expired entries for every tracked stack using each entity's world's full time (multi-world safe).
     */
    public void pruneAllUsingLoadedEntities() {
        for (UUID id : new HashSet<>(cooldowns.keySet())) {
            Entity e = Bukkit.getEntity(id);
            if (e instanceof LivingEntity living && living.isValid()) {
                prune(id, living.getWorld().getFullTime());
            }
        }
    }

    public int countActive(UUID entityId, long worldFullTime) {
        prune(entityId, worldFullTime);
        ArrayDeque<Long> d = cooldowns.get(entityId);
        return d == null ? 0 : d.size();
    }

    /**
     * True when every animal in the stack has an active cooldown slot (cannot breed-feed another out yet).
     */
    public boolean isFullStackOnBreedCooldown(BigInteger stackAmount, UUID entityId, long worldFullTime) {
        if (stackAmount.compareTo(BigInteger.ONE) <= 0) {
            return false;
        }
        int active = countActive(entityId, worldFullTime);
        return stackAmount.compareTo(BigInteger.valueOf(active)) <= 0;
    }

    /**
     * Shortest remaining ticks until any active cooldown expires (0 if none).
     */
    public long shortestRemainingWaitTicks(UUID entityId, long worldFullTime) {
        prune(entityId, worldFullTime);
        ArrayDeque<Long> d = cooldowns.get(entityId);
        if (d == null || d.isEmpty()) {
            return 0;
        }
        long min = Long.MAX_VALUE;
        for (Long expiry : d) {
            min = Math.min(min, expiry - worldFullTime);
        }
        return min > 0 ? min : 0;
    }

    public void addCooldownEnd(UUID entityId, long cooldownUntil) {
        cooldowns.computeIfAbsent(entityId, u -> new ArrayDeque<>()).addLast(cooldownUntil);
    }

    public int incrementMergedBackCount(UUID survivorId) {
        return mergedBackCounts.computeIfAbsent(survivorId, u -> new AtomicInteger()).incrementAndGet();
    }

    public int getMergedBackCount(UUID entityId) {
        AtomicInteger a = mergedBackCounts.get(entityId);
        return a == null ? 0 : a.get();
    }

    private void transferMergedBackCount(UUID fromId, @Nullable UUID toId) {
        AtomicInteger m = mergedBackCounts.remove(fromId);
        if (m == null || toId == null) {
            return;
        }
        mergedBackCounts.compute(toId, (k, v) -> {
            if (v == null) {
                return m;
            }
            v.addAndGet(m.get());
            return v;
        });
    }

    /**
     * Full merge: consumed entity is removed. All cooldown slots move to survivor and trim to new stack size.
     */
    public void onFullMerge(UUID survivorId, UUID consumedId, BigInteger survivorNewAmount, long worldFullTime) {
        ArrayDeque<Long> surv = cooldowns.remove(survivorId);
        ArrayDeque<Long> cons = cooldowns.remove(consumedId);
        ArrayDeque<Long> merged = new ArrayDeque<>();
        if (surv != null) {
            pruneDequeInPlace(surv, worldFullTime);
            merged.addAll(surv);
        }
        if (cons != null) {
            pruneDequeInPlace(cons, worldFullTime);
            merged.addAll(cons);
        }
        trimToStackSize(merged, survivorNewAmount);
        if (!merged.isEmpty()) {
            cooldowns.put(survivorId, merged);
        }
        transferMergedBackCount(consumedId, survivorId);
    }

    /**
     * Partial merge: both entities survive. Split combined cooldowns between them.
     */
    public void onPartialMerge(UUID survivorId, UUID consumedId, BigInteger survivorFinalAmount,
                               BigInteger consumedRemainingAmount, long worldFullTime) {
        ArrayDeque<Long> surv = cooldowns.remove(survivorId);
        ArrayDeque<Long> cons = cooldowns.remove(consumedId);
        ArrayDeque<Long> all = new ArrayDeque<>();
        if (surv != null) {
            pruneDequeInPlace(surv, worldFullTime);
            all.addAll(surv);
        }
        if (cons != null) {
            pruneDequeInPlace(cons, worldFullTime);
            all.addAll(cons);
        }
        BigInteger totalAnimals = survivorFinalAmount.add(consumedRemainingAmount);
        trimToStackSize(all, totalAnimals);

        int survCap = capToInt(survivorFinalAmount);
        ArrayDeque<Long> forSurv = new ArrayDeque<>();
        for (int i = 0; i < survCap && !all.isEmpty(); i++) {
            forSurv.addLast(all.pollFirst());
        }
        if (!forSurv.isEmpty()) {
            cooldowns.put(survivorId, forSurv);
        }
        if (!all.isEmpty()) {
            trimToStackSize(all, consumedRemainingAmount);
            cooldowns.put(consumedId, all);
        }
    }

    /**
     * When one stacked adult peels into a baby stack: move oldest cooldown slots to the baby stack first (sizes after peel).
     */
    public void splitParentStackForBabyMob(UUID parentStackId, UUID babyStackId, BigInteger parentAmount, BigInteger babyAmount, long worldFullTime) {
        ArrayDeque<Long> d = cooldowns.remove(parentStackId);
        if (d == null) {
            return;
        }
        pruneDequeInPlace(d, worldFullTime);
        BigInteger total = parentAmount.add(babyAmount);
        trimToStackSize(d, total);
        int b = capToInt(babyAmount);
        ArrayDeque<Long> forBaby = new ArrayDeque<>();
        for (int i = 0; i < b && !d.isEmpty(); i++) {
            forBaby.addLast(d.pollFirst());
        }
        if (!forBaby.isEmpty()) {
            cooldowns.put(babyStackId, forBaby);
        }
        if (!d.isEmpty()) {
            cooldowns.put(parentStackId, d);
        }
    }

    /**
     * When a stacked mob dies: drop up to {@code killed} newest cooldown entries, then attach the rest to {@code survivorId} if present.
     */
    public void onStackDeath(UUID deadId, BigInteger killed, @Nullable UUID survivorId, BigInteger survivorAmount, long worldFullTime) {
        ArrayDeque<Long> d = cooldowns.remove(deadId);
        AtomicInteger merged = mergedBackCounts.remove(deadId);
        if (d != null) {
            pruneDequeInPlace(d, worldFullTime);
            int kill = capToInt(killed.min(BigInteger.valueOf(Integer.MAX_VALUE)));
            int drop = Math.min(kill, d.size());
            for (int i = 0; i < drop; i++) {
                d.pollLast();
            }
            if (survivorId != null && survivorAmount.compareTo(BigInteger.ZERO) > 0) {
                trimToStackSize(d, survivorAmount);
                if (!d.isEmpty()) {
                    cooldowns.put(survivorId, d);
                }
                if (merged != null) {
                    mergedBackCounts.compute(survivorId, (k, v) -> {
                        if (v == null) {
                            return merged;
                        }
                        v.addAndGet(merged.get());
                        return v;
                    });
                }
            }
        } else if (merged != null && survivorId != null && survivorAmount.compareTo(BigInteger.ZERO) > 0) {
            mergedBackCounts.compute(survivorId, (k, v) -> {
                if (v == null) {
                    return merged;
                }
                v.addAndGet(merged.get());
                return v;
            });
        }
    }

    private static void pruneDequeInPlace(ArrayDeque<Long> d, long worldFullTime) {
        d.removeIf(expiry -> expiry <= worldFullTime);
    }

    private static void trimToStackSize(ArrayDeque<Long> d, BigInteger stackAmount) {
        while (d.size() > 0 && BigInteger.valueOf(d.size()).compareTo(stackAmount) > 0) {
            d.pollLast();
        }
    }

    private static int capToInt(BigInteger b) {
        if (b.compareTo(BigInteger.valueOf(Integer.MAX_VALUE)) >= 0) {
            return Integer.MAX_VALUE;
        }
        return b.intValue();
    }
}
