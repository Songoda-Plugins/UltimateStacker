package com.songoda.ultimatestacker.stack.entity.task;

import com.songoda.core.compatibility.folia.EntityTaskScheduler;
import com.songoda.core.compatibility.folia.SchedulerTask;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.hooks.internal.ReloadHook;
import com.songoda.core.vinject.annotation.RegisterReloadHook;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.config.MobConfig;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.annotation.lifecycle.OnDestroy;
import net.vortexdevelopment.vinject.annotation.lifecycle.PostConstruct;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.LivingEntity;

import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadLocalRandom;

@Component
@RegisterReloadHook
public final class MobStackScheduler implements ReloadHook {

    @Inject
    private MobConfig mobConfig;

    @Inject
    private MobStackTask mobStackTask;

    private final Queue<QueuedMob> queuedMobs = new ConcurrentLinkedQueue<>();
    private final ConcurrentHashMap<UUID, Long> pendingMobGenerations = new ConcurrentHashMap<>();
    private EntityTaskScheduler<LivingEntity> scheduler;
    private SchedulerTask foliaDispatcherTask;
    private volatile boolean running;
    private volatile long generation;
    private long lastRefillNanos;
    private double checkTokens;

    @PostConstruct
    public synchronized void start() {
        refreshScheduler();
    }

    @Override
    public synchronized void onReload() {
        refreshScheduler();
    }

    private void refreshScheduler() {
        if (!mobConfig.isEnabled() || !mobConfig.isTaskEnabled()) {
            stopScheduler();
            return;
        }
        if (scheduler != null) {
            return;
        }
        running = true;
        long schedulerGeneration = ++generation;
        lastRefillNanos = System.nanoTime();
        checkTokens = 0.0;
        scheduler = EntityTaskScheduler.startBatches(
                UltimateStacker.getInstance(),
                LivingEntity.class,
                new NamespacedKey(UltimateStacker.getInstance(), "mob_stacking_task"),
                () -> mobConfig.isEnabled() && mobConfig.isTaskEnabled(),
                this::isWorldEnabled,
                () -> mobConfig.getTaskInterval(),
                this::randomInitialDelay,
                entity -> !(entity instanceof HumanEntity || entity instanceof ArmorStand || entity instanceof EnderDragon),
                entities -> processEntityBatch(entities, schedulerGeneration)
        );
        if (SchedulerUtils.isFolia()) {
            foliaDispatcherTask = SchedulerUtils.runTaskTimer(UltimateStacker.getInstance(), this::dispatchQueuedMobs, 1L, 1L);
        }
    }

    private long randomInitialDelay() {
        long interval = Math.max(1L, mobConfig.getTaskInterval());
        return ThreadLocalRandom.current().nextLong(1L, interval + 1L);
    }

    private void processEntityBatch(List<LivingEntity> entities, long schedulerGeneration) {
        if (!SchedulerUtils.isFolia()) {
            mobStackTask.processEntities(entities);
            return;
        }
        for (LivingEntity entity : entities) {
            enqueue(entity, schedulerGeneration);
        }
    }

    private void enqueue(LivingEntity entity, long schedulerGeneration) {
        if (!running || schedulerGeneration != generation) {
            return;
        }
        UUID entityId = entity.getUniqueId();
        Long existingGeneration = pendingMobGenerations.putIfAbsent(entityId, schedulerGeneration);
        if (existingGeneration != null) {
            if (existingGeneration == schedulerGeneration
                    || !pendingMobGenerations.replace(entityId, existingGeneration, schedulerGeneration)) {
                return;
            }
        }
        if (!running || schedulerGeneration != generation) {
            pendingMobGenerations.remove(entityId, schedulerGeneration);
            return;
        }
        queuedMobs.add(new QueuedMob(entity, entityId, schedulerGeneration));
    }

    private void dispatchQueuedMobs() {
        if (!running || scheduler == null || !mobConfig.isEnabled() || !mobConfig.isTaskEnabled()) {
            return;
        }
        int limit = mobConfig.getMaxChecksPerSecond();
        int dispatchBudget = limit <= 0 ? Integer.MAX_VALUE : takeDispatchBudget(limit);
        for (int dispatched = 0; dispatched < dispatchBudget; dispatched++) {
            QueuedMob queuedMob = queuedMobs.poll();
            if (queuedMob == null) {
                return;
            }
            if (queuedMob.generation() != generation) {
                pendingMobGenerations.remove(queuedMob.entityId(), queuedMob.generation());
                continue;
            }
            dispatch(queuedMob);
        }
    }

    private int takeDispatchBudget(int maxChecksPerSecond) {
        long now = System.nanoTime();
        double elapsedSeconds = (now - lastRefillNanos) / 1_000_000_000.0;
        lastRefillNanos = now;
        int maxPerTick = Math.max(1, (int) Math.ceil(maxChecksPerSecond / 20.0));
        checkTokens = Math.min(maxPerTick, checkTokens + elapsedSeconds * maxChecksPerSecond);
        int budget = Math.min(maxPerTick, (int) checkTokens);
        checkTokens -= budget;
        return budget;
    }

    private void dispatch(QueuedMob queuedMob) {
        LivingEntity entity = queuedMob.entity();
        try {
            SchedulerUtils.runEntityTask(UltimateStacker.getInstance(), entity, () -> {
                try {
                    if (running && queuedMob.generation() == generation
                            && SchedulerUtils.isOwnedByCurrentRegion(entity) && entity.isValid() && !entity.isDead()
                            && isWorldEnabled(entity.getWorld())) {
                        mobStackTask.processEntities(List.of(entity));
                    }
                } finally {
                    pendingMobGenerations.remove(queuedMob.entityId(), queuedMob.generation());
                }
            }, () -> pendingMobGenerations.remove(queuedMob.entityId(), queuedMob.generation()));
        } catch (RuntimeException exception) {
            pendingMobGenerations.remove(queuedMob.entityId(), queuedMob.generation());
            UltimateStacker.getInstance().getLogger().warning("Failed to dispatch a periodic mob stacking check: " + exception.getMessage());
        }
    }

    private boolean isWorldEnabled(World world) {
        List<String> disabledWorlds = mobConfig.getDisabledWorlds();
        return disabledWorlds == null || disabledWorlds.stream().noneMatch(name -> name != null && name.equalsIgnoreCase(world.getName()));
    }

    @OnDestroy
    public synchronized void stop() {
        stopScheduler();
    }

    private void stopScheduler() {
        running = false;
        generation++;
        if (scheduler != null) {
            scheduler.close();
            scheduler = null;
        }
        if (foliaDispatcherTask != null) {
            SchedulerUtils.cancelTask(foliaDispatcherTask);
            foliaDispatcherTask = null;
        }
        queuedMobs.clear();
        pendingMobGenerations.clear();
        checkTokens = 0.0;
    }

    private record QueuedMob(LivingEntity entity, UUID entityId, long generation) {
    }
}
