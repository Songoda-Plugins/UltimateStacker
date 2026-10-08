package net.vortexdevelopment.ultimatestacker.stack.entity.task;

import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.lifecycle.PostConstruct;
import com.songoda.core.hooks.internal.ReloadHook;
import net.vortexdevelopment.ultimatestacker.UltimateStacker;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.entity.StackedEntityManager;
import net.vortexdevelopment.ultimatestacker.config.MobConfig;
import net.vortexdevelopment.ultimatestacker.config.SpawnerConfig;
import net.vortexdevelopment.ultimatestacker.stack.entity.MobEntityStateCopy;
import net.vortexdevelopment.ultimatestacker.stack.entity.StackBreedCooldownRegistry;
import net.vortexdevelopment.ultimatestacker.stack.spawner.SpawnerMobEffects;
import net.vortexdevelopment.ultimatestacker.stack.entity.StackedEntityImpl;
import net.vortexdevelopment.ultimatestacker.stack.entity.StackedEntityManagerImpl;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import net.vortexdevelopment.ultimatestacker.api.common.Keys;

import java.math.BigInteger;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@net.vortexdevelopment.vinject.annotation.component.Component
public class MobStackTask implements ReloadHook {

    @Inject
    private MobConfig mobConfig;

    @Inject
    private StackedEntityManager stackedEntityManager;

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private UltimateStacker plugin;

    @Inject
    private StackBreedCooldownRegistry stackBreedCooldownRegistry;

    private BukkitTask task;
    private String sessionUuid = UUID.randomUUID().toString();

    @PostConstruct
    public void start() {
        schedule();
    }

    @Override
    public void onReload() {
        sessionUuid = UUID.randomUUID().toString();
        if (task != null && !task.isCancelled()) {
            task.cancel();
        }
        schedule();
    }

    private void schedule() {
        if (!mobConfig.isEnabled()) return;

        task = new BukkitRunnable() {
            @Override
            public void run() {
                runStacking();
            }
        }.runTaskTimer(plugin, mobConfig.getTaskInterval(), mobConfig.getTaskInterval());
    }

    public void runStacking() {
        if (!mobConfig.isEnabled()) return;

        if (mobConfig.isBreedSplitTrackStackCooldowns()) {
            stackBreedCooldownRegistry.pruneAllUsingLoadedEntities();
        }

        for (World world : Bukkit.getWorlds()) {
            // Basic optimization: skip disabled worlds if we had that config
            
            // Get all living entities
            for (LivingEntity entity : world.getLivingEntities()) {
                if (!entity.isValid() || entity.isDead() || entity.getHealth() <= 0) {
                    continue;
                }
                cleanupExpiredBreedNoMergePdc(entity);
                if (mobConfig.isBabyGrowSplitEnabled()) {
                    trySplitStackedBabyGrown(entity);
                }

                if (!isValidCandidate(entity)) continue;

                // Check if already processed in this session
                String entitySession = entity.getPersistentDataContainer().get(Keys.STACK_SESSION, PersistentDataType.STRING);
                if (sessionUuid.equals(entitySession)) {
                    continue;
                }

                // Find nearby entities
                double radius = mobConfig.getMergeRadius();
                Collection<Entity> nearby = entity.getNearbyEntities(radius, radius, radius);

                boolean merged = false;
                for (Entity target : nearby) {
                    if (target instanceof LivingEntity && isValidCandidate((LivingEntity) target)) {
                        if (tryStack(entity, (LivingEntity) target)) {
                            merged = true;
                            break;
                        }
                    }
                }

                if (!merged && entity.isValid()) {
                    // Mark as processed for this session
                    entity.getPersistentDataContainer().set(Keys.STACK_SESSION, PersistentDataType.STRING, sessionUuid);
                }
            }
        }
    }

    private boolean isValidCandidate(LivingEntity entity) {
        if (!entity.isValid() || entity.isDead() || entity.getHealth() <= 0) return false;
        if (entity instanceof Player || entity instanceof ArmorStand) return false;
        
        // Configurable checks
        if (mobConfig.isStackCustomNamed() && entity.getCustomName() != null && stackedEntityManager.getStackedEntity(entity) == null) {
            // If stacking custom named enabled, but it is not already a stack, we might need logic.
        }
        
        if (!mobConfig.isStackCustomNamed()) {
            // Check for player-applied custom name via PDC
            if (entity.getPersistentDataContainer().has(Keys.CUSTOM_NAMED, PersistentDataType.BYTE)) {
                return false;
            }
            
            // Also check legacy/standard custom name if no PDC (e.g. named by other plugins or before update)
            // But only if it's NOT a stacked entity managed by us
            if (entity.getCustomName() != null && stackedEntityManager.getStackedEntity(entity) == null) {
                 return false;
            }
        }

        if (mobConfig.isStackOnSurfaceOnly() && !canFly(entity) && !entity.isOnGround()) {
             // Basic surface check (not robust for swimming etc but matches request spirit)
             return false;
        }

        return true;
    }

    private boolean tryStack(LivingEntity source, LivingEntity target) {
        if (source.getUniqueId().equals(target.getUniqueId())) return false;
        if (source.getType() != target.getType()) return false;
        
        // Check similarity (Traits)
        if (!stackedEntityManager.areSimilar(source, target)) return false;

        LivingEntity survivor = target;
        LivingEntity consumed = source;

        // Priority checks (fly down)
        if (canFly(source) && mobConfig.isStackFlyingDownwards()) {
            if (source.getLocation().getY() < target.getLocation().getY()) {
                 survivor = source;
                 consumed = target;
            } else if (source.getLocation().getY() > target.getLocation().getY()) {
                 survivor = target;
                 consumed = source;
            } else {
                // Same height, use merge method
                MobConfig.MergeMethod method = mobConfig.getMergeMethod();
                if (method == MobConfig.MergeMethod.OLDEST) {
                    if (source.getTicksLived() > target.getTicksLived()) {
                        survivor = source;
                        consumed = target;
                    }
                } else if (method == MobConfig.MergeMethod.YOUNGEST) {
                    if (source.getTicksLived() < target.getTicksLived()) {
                        survivor = source;
                        consumed = target;
                    }
                }
            }
        } else {
            MobConfig.MergeMethod method = mobConfig.getMergeMethod();
            if (method == MobConfig.MergeMethod.OLDEST) {
                if (source.getTicksLived() > target.getTicksLived()) {
                    survivor = source;
                    consumed = target;
                }
            } else if (method == MobConfig.MergeMethod.YOUNGEST) {
                if (source.getTicksLived() < target.getTicksLived()) {
                    survivor = source;
                    consumed = target;
                }
            }
        }

        // Perform merge
        return stackedEntityManager.mergeStack(survivor, consumed);
    }


    private boolean canFly(LivingEntity entity) {
        EntityType type = entity.getType();
        return type == EntityType.GHAST || type == EntityType.BLAZE || type == EntityType.PHANTOM || type == EntityType.BAT || type == EntityType.BEE || type == EntityType.PARROT;
    }

    /**
     * When many babies share one stacked entity and vanilla ages them into one adult, peel one adult off
     * and keep the rest as a baby stack. {@link Keys#STACK_BABY_MARKER} distinguishes this from normal adult stacks.
     */
    private void trySplitStackedBabyGrown(LivingEntity entity) {
        var pdc = entity.getPersistentDataContainer();
        StackedEntityImpl stack = (StackedEntityImpl) stackedEntityManager.getStackedEntity(entity);

        if (!(entity instanceof Ageable ageable)) {
            pdc.remove(Keys.STACK_BABY_MARKER);
            pdc.remove(Keys.LAST_STACKED_BABY_AGE);
            return;
        }

        if (stack == null || stack.getAmount().compareTo(BigInteger.ONE) <= 0) {
            pdc.remove(Keys.STACK_BABY_MARKER);
            pdc.remove(Keys.LAST_STACKED_BABY_AGE);
            return;
        }

        if (!ageable.isAdult()) {
            pdc.set(Keys.STACK_BABY_MARKER, PersistentDataType.BYTE, (byte) 1);
            pdc.set(Keys.LAST_STACKED_BABY_AGE, PersistentDataType.INTEGER, ageable.getAge());
            return;
        }

        if (!pdc.has(Keys.STACK_BABY_MARKER, PersistentDataType.BYTE)) {
            pdc.remove(Keys.LAST_STACKED_BABY_AGE);
            return;
        }

        BigInteger n = stack.getAmount();
        Integer lastAge = pdc.get(Keys.LAST_STACKED_BABY_AGE, PersistentDataType.INTEGER);
        int babyAge = lastAge != null ? lastAge : -24000;
        if (babyAge >= 0) {
            babyAge = -1;
        }

        pdc.remove(Keys.STACK_BABY_MARKER);
        pdc.remove(Keys.LAST_STACKED_BABY_AGE);

        stack.removeAmount(n.subtract(BigInteger.ONE));

        var rng = ThreadLocalRandom.current();
        org.bukkit.Location loc = entity.getLocation().clone().add(rng.nextDouble(-0.35, 0.35), 0.02, rng.nextDouble(-0.35, 0.35));
        LivingEntity baby;
        try {
            StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.set(true);
            baby = (LivingEntity) entity.getWorld().spawnEntity(loc, entity.getType());
        } finally {
            StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.set(false);
        }

        MobEntityStateCopy.copyPersistentData(entity, baby);
        MobEntityStateCopy.copyEntityAttributes(entity, baby);
        SpawnerMobEffects.applyIfSpawnerMob(baby, spawnerConfig);
        if (baby instanceof Ageable babyAg) {
            babyAg.setAge(babyAge);
            babyAg.setAgeLock(ageable.getAgeLock());
        }

        baby.getPersistentDataContainer().remove(Keys.STACK_SESSION);
        entity.getPersistentDataContainer().remove(Keys.STACK_SESSION);

        BigInteger babyStackAmount = n.subtract(BigInteger.ONE);
        stackedEntityManager.createStack(baby, babyStackAmount);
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

    private static void cleanupExpiredBreedNoMergePdc(LivingEntity entity) {
        var pdc = entity.getPersistentDataContainer();
        if (!pdc.has(Keys.BREED_NO_MERGE_UNTIL, PersistentDataType.LONG)) {
            return;
        }
        Long until = pdc.get(Keys.BREED_NO_MERGE_UNTIL, PersistentDataType.LONG);
        if (until != null && entity.getWorld().getFullTime() >= until) {
            pdc.remove(Keys.BREED_NO_MERGE_UNTIL);
        }
    }
}
