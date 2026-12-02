package com.songoda.ultimatestacker.stack.entity;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.hooks.MobStackingHooks;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.event.entity.MobStackEvent;
import com.songoda.ultimatestacker.api.modules.loot.LootContext;
import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import com.songoda.ultimatestacker.api.modules.loot.PlayerLootSnapshot;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntity;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntityManager;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.config.MobsConfig;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.config.item.MobSetting;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Location;
import org.bukkit.entity.Animals;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.songoda.ultimatestacker.loot.evaluator.PlayerLootSnapshotService;
import com.songoda.ultimatestacker.stack.entity.breed.StackBreedCooldownRegistry;
import com.songoda.ultimatestacker.stack.entity.death.MobStackSplitHandler;
import com.songoda.ultimatestacker.stack.entity.display.MobNameDisplayHandler;
import com.songoda.ultimatestacker.stack.entity.merge.MobBatchMergeHandler;
import com.songoda.ultimatestacker.stack.entity.merge.MobPairMergeHandler;
import com.songoda.ultimatestacker.stack.entity.merge.MobSimilarityEvaluator;
import com.songoda.ultimatestacker.stack.entity.merge.MobStackCandidates;
import com.songoda.ultimatestacker.stack.entity.merge.PreSpawnStackHandler;

@net.vortexdevelopment.vinject.annotation.component.Component
public class StackedEntityManagerImpl implements StackedEntityManager {

    /**
     * When true, {@link #handleEntitySpawn(LivingEntity)} skips stacking (breed-split spawns must not merge before love mode is applied).
     */
    public static final ThreadLocal<Boolean> SKIP_STACKING_ON_SPAWN = ThreadLocal.withInitial(() -> false);

    private static final ThreadLocal<Set<UUID>> MERGING_ENTITIES = new ThreadLocal<>();

    @Inject
    private MobConfig mobConfig;

    @Inject
    private MobsConfig mobsConfig;

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private LootManager lootManager;

    @Inject
    private PlayerLootSnapshotService playerLootSnapshotService;

    @Inject
    private StackBreedCooldownRegistry stackBreedCooldownRegistry;

    private final Map<UUID, Long> lastNameUpdateTick = new ConcurrentHashMap<>();
    private final Set<UUID> pendingNameUpdate = ConcurrentHashMap.newKeySet();


    @Override
    public boolean isEnabled() {
        return mobConfig.isEnabled();
    }

    @Override
    public boolean isEntityTypeEnabledForStacking(@NotNull EntityType entityType) {
        if (!mobConfig.isEnabled()) {
            return false;
        }

        MobSetting setting = mobsConfig.getSettings(entityType);
        if (setting != null && !setting.isEnabled()) {
            return false;
        }

        // Add any custom logic for entities that shouldn't be stackable
        return entityType.isAlive() && entityType.isSpawnable();
    }

    @Override
    public boolean canStack(@NotNull LivingEntity entity) {
        requireEntityOwner(entity);
        if (!entity.isValid() || entity.isDead() || entity.getHealth() <= 0
                || entity instanceof HumanEntity || entity instanceof ArmorStand || entity instanceof EnderDragon) {
            return false;
        }
        if (!isEntityTypeEnabledForStacking(entity.getType())) {
            return false;
        }

        PersistentDataContainer data = entity.getPersistentDataContainer();
        if (mobConfig.isWorldDisabled(entity.getWorld().getName())) {
            return false;
        }
        if (!mobConfig.isStackCustomNamed()
                && (data.has(Keys.CUSTOM_NAMED, PersistentDataType.BYTE)
                || entity.customName() != null && !data.has(Keys.STACK_AMOUNT, PersistentDataType.STRING))) {
            return false;
        }
        if (!MobStackingHooks.canStack(entity, mobConfig.getEnabledCustomEntityPlugins(), mobConfig.getBlacklistedCustomEntities())) {
            return false;
        }

        List<String> stackReasons = mobConfig.getStackReasons();
        if (!mobConfig.isStackOnlyFromSpawners() && stackReasons != null && !stackReasons.isEmpty()) {
            String spawnReason = entity.getPersistentDataContainer().get(Keys.SPAWN_REASON, PersistentDataType.STRING);
            boolean spawnerMob = entity.getPersistentDataContainer().has(Keys.SPAWNER_MOB, PersistentDataType.BYTE);
            boolean allowedReason = spawnReason != null && stackReasons.stream().anyMatch(reason -> reason.equalsIgnoreCase(spawnReason));
            if (!allowedReason && !spawnerMob) {
                boolean externalSpawner = entity.hasMetadata("ESData") && !entity.getMetadata("ESData").isEmpty();
                if (!externalSpawner) {
                    return false;
                }
            }
        }

        if (mobConfig.isStackOnlyFromSpawners()) {
            boolean spawnerMob = entity.getPersistentDataContainer().has(Keys.SPAWNER_MOB, PersistentDataType.BYTE);
            boolean initialStack = entity.getPersistentDataContainer().has(Keys.INITIAL_STACK, PersistentDataType.STRING);
            if (!spawnerMob && !initialStack) {
                boolean externalSpawner = entity.hasMetadata("ESData") && !entity.getMetadata("ESData").isEmpty();
                if (!externalSpawner) {
                    return false;
                }
            }
        }

        if (PreSpawnStackHandler.hasIgnoredPdcKey(data, mobConfig)) {
            return false;
        }

        if (entity instanceof Animals) {
            Long breedNoMergeUntil = entity.getPersistentDataContainer().get(Keys.BREED_NO_MERGE_UNTIL, PersistentDataType.LONG);
            if (breedNoMergeUntil != null && breedNoMergeUntil > 0) {
                long now = entity.getWorld().getFullTime();
                return now >= breedNoMergeUntil;
            }
        }

        if (mobConfig.isStackOnSurfaceOnly() && !canFly(entity) && entity.getType() != EntityType.SHULKER
                && !isOnGroundOrSurface(entity)) {
            return false;
        }

        return true;
    }

    @Override
    public StackedEntity getStackedEntity(@NotNull LivingEntity entity) {
        requireEntityOwner(entity);
        // Get it from PDC
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        if (pdc.has(Keys.STACK_AMOUNT, PersistentDataType.STRING)) {
            return new StackedEntityImpl((LivingEntity) entity);
        }
        return null;
    }

    @Override
    public @NotNull Map<ItemStack, BigInteger> calculateLoot(@NotNull LivingEntity entity) {
        requireEntityOwner(entity);
        if (SchedulerUtils.isFolia()) {
            String lastDamagerUuid = entity.getPersistentDataContainer().get(Keys.LAST_PLAYER_DAMAGER, PersistentDataType.STRING);
            String lastKillerUuid = entity.getPersistentDataContainer().get(Keys.LAST_PLAYER_KILLER, PersistentDataType.STRING);
            UUID damagerId = parsePlayerId(lastDamagerUuid);
            UUID killerId = parsePlayerId(lastKillerUuid);
            UUID snapshotId = killerId != null ? killerId : damagerId;
            PlayerLootSnapshot snapshot = snapshotId == null
                    ? PlayerLootSnapshot.EMPTY
                    : getCapturedLootSnapshot(entity, snapshotId);
            return calculateLoot(entity, snapshot, damagerId != null, killerId != null || damagerId != null && mobConfig.isPlayerKillIfDamagedByPlayer());
        }

        Player killer = entity.getKiller();
        if (killer != null) {
            return calculateLoot(entity, getCapturedLootSnapshot(entity, killer.getUniqueId()), true, true);
        }
        String lastDamagerUuid = entity.getPersistentDataContainer().get(Keys.LAST_PLAYER_DAMAGER, PersistentDataType.STRING);
        UUID lastDamagerId = parsePlayerId(lastDamagerUuid);
        if (lastDamagerId == null) {
            return calculateLoot(entity, PlayerLootSnapshot.EMPTY, false, false);
        }
        return calculateLoot(entity, getCapturedLootSnapshot(entity, lastDamagerId), true, mobConfig.isPlayerKillIfDamagedByPlayer());
    }

    private PlayerLootSnapshot getCapturedLootSnapshot(LivingEntity entity, UUID playerId) {
        PersistentDataContainer data = entity.getPersistentDataContainer();
        Integer looting = data.get(Keys.LAST_PLAYER_LOOTING, PersistentDataType.INTEGER);
        Integer fireAspect = data.get(Keys.LAST_PLAYER_FIRE_ASPECT, PersistentDataType.INTEGER);
        Integer knockback = data.get(Keys.LAST_PLAYER_KNOCKBACK, PersistentDataType.INTEGER);
        if (looting != null && fireAspect != null && knockback != null) {
            return new PlayerLootSnapshot(looting, fireAspect, knockback);
        }
        return playerLootSnapshotService.getSnapshot(playerId);
    }

    @Override
    public @NotNull Map<ItemStack, BigInteger> calculateLoot(@NotNull LivingEntity entity, @NotNull PlayerLootSnapshot killerSnapshot) {
        requireEntityOwner(entity);
        String lastDamagerUuid = entity.getPersistentDataContainer().get(Keys.LAST_PLAYER_DAMAGER, PersistentDataType.STRING);
        String lastKillerUuid = entity.getPersistentDataContainer().get(Keys.LAST_PLAYER_KILLER, PersistentDataType.STRING);
        boolean playerDamaged = parsePlayerId(lastDamagerUuid) != null;
        boolean playerKilled = parsePlayerId(lastKillerUuid) != null || playerDamaged && mobConfig.isPlayerKillIfDamagedByPlayer();
        return calculateLoot(entity, killerSnapshot, playerDamaged, playerKilled);
    }

    private @NotNull Map<ItemStack, BigInteger> calculateLoot(@NotNull LivingEntity entity, @NotNull PlayerLootSnapshot killerSnapshot,
                                                              boolean playerDamaged, boolean playerKilled) {
        requireEntityOwner(entity);
        MobSetting setting = mobsConfig.getSettings(entity.getType());
        if (!mobConfig.isCustomLootEnabled() || setting != null && !setting.isCustomLootEnabled()) {
            return Map.of();
        }

        StackedEntity stackedEntity = getStackedEntity(entity);
        BigInteger stackAmount = stackedEntity == null ? BigInteger.ONE : stackedEntity.getAmount();
        return lootManager.generateLoot(LootContext.forEntity(entity)
                .stackAmount(stackAmount)
                .playerKilled(playerKilled)
                .playerDamaged(playerDamaged)
                .killerSnapshot(killerSnapshot)
                .build());
    }

    private UUID parsePlayerId(String value) {
        if (value == null) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    @Override
    public @NotNull StackedEntity createStack(@NotNull LivingEntity entity, @NotNull BigInteger amount) {
        requireEntityOwner(entity);
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        StackedEntityImpl stackedEntity = new StackedEntityImpl(entity, amount);

        // Apply custom name if enabled
        if (mobConfig.isDisplayStackInName()) {
            updateName(stackedEntity);
        }

        return stackedEntity;
    }

    @Override
    public @NotNull StackedEntity takeAndSpawn(@NotNull StackedEntity stackedEntity, @NotNull Location location) {
        return takeAndSpawn(stackedEntity, BigInteger.ONE, location);
    }

    @Override
    public @NotNull StackedEntity takeAndSpawn(@NotNull StackedEntity stackedEntity, @NotNull BigInteger amount, @NotNull Location location) {
        return MobStackSplitHandler.takeAndSpawn(stackedEntity, amount, location, this, spawnerConfig, mobConfig);
    }

    @Override
    public boolean mergeStack(@NotNull LivingEntity targetEntity, @NotNull LivingEntity sourceEntity) {
        requireEntityOwner(targetEntity);
        requireEntityOwner(sourceEntity);
        return MobPairMergeHandler.mergeStack(targetEntity, sourceEntity, this, mobConfig, stackBreedCooldownRegistry, MERGING_ENTITIES);
    }


    /**
     * Absorbs a compatible crowd in one pass. Without external merge listeners or per-animal
     * cooldown bookkeeping, the survivor's amount and display name are written only once.
     * Registered listeners retain the public pairwise merge event behavior.
     */
    public void mergeCandidates(LivingEntity target, List<LivingEntity> candidates) {
        if (MobStackEvent.getHandlerList().getRegisteredListeners().length > 0 || mobConfig.isBreedSplitTrackStackCooldowns()) {
            for (LivingEntity source : candidates) {
                if (!target.isValid() || new StackedEntityImpl(target).getAmount().compareTo(getMaximumStackSize(target.getType())) >= 0) {
                    return;
                }
                if (source != target && source.isValid()) {
                    mergeStack(target, source);
                }
            }
            return;
        }
        requireEntityOwner(target);
        MobBatchMergeHandler.mergeBatch(target, candidates, this, mobConfig, MERGING_ENTITIES);
    }

    public boolean exceedsChunkStackLimit(LivingEntity target, BigInteger targetAmount, BigInteger sourceAmount) {

        int limit = mobConfig.getMaxPerTypeStacksPerChunk();
        return limit > 0 && targetAmount.compareTo(BigInteger.ONE) <= 0 && sourceAmount.compareTo(BigInteger.ONE) <= 0
                && countStackedEntitiesInChunk(target) >= limit;
    }

    public BigInteger getMaximumStackSize(EntityType type) {
        MobSetting setting = mobsConfig.getSettings(type);
        int maximum = setting != null && setting.getMaxStackSize() > 0 ? setting.getMaxStackSize() : mobConfig.getMaxStackSize();
        return BigInteger.valueOf(Math.max(1, maximum));
    }

    private int countStackedEntitiesInChunk(LivingEntity entity) {
        int count = 0;
        for (Entity candidate : entity.getChunk().getEntities()) {
            if (!SchedulerUtils.isOwnedByCurrentRegion(candidate)
                    || !(candidate instanceof LivingEntity living) || living.isDead() || living.getType() != entity.getType()) {
                continue;
            }
            StackedEntity stacked = getStackedEntity(living);
            if (stacked != null && stacked.getAmount().compareTo(BigInteger.ONE) > 0) {
                count++;
            }
        }
        return count;
    }

    public void applyBreedSplitProductMerged(LivingEntity survivor, long worldFullTime) {
        long cd = mobConfig.getBreedSplitStackBreedCooldownTicks();
        if (cd > 0) {
            stackBreedCooldownRegistry.addCooldownEnd(survivor.getUniqueId(), worldFullTime + cd);
        }
        if (mobConfig.isBreedSplitTrackMergedBackCount()) {
            stackBreedCooldownRegistry.incrementMergedBackCount(survivor.getUniqueId());
        }
    }

    @Override
    public void removeStack(@NotNull LivingEntity entity) {
        requireEntityOwner(entity);
        StackedEntity stackedEntity = getStackedEntity(entity);
        if (stackedEntity != null) {
            // Clear PDC
            entity.getPersistentDataContainer().remove(Keys.STACK_AMOUNT);

            // Clear custom name
            entity.customName(null);
            entity.setCustomNameVisible(false);
        }
        UUID uuid = entity.getUniqueId();
        lastNameUpdateTick.remove(uuid);
        pendingNameUpdate.remove(uuid);
        stackBreedCooldownRegistry.clear(uuid);
    }

    @Override
    public void handleEntitySpawn(@NotNull LivingEntity entity) {
        requireEntityOwner(entity);
        if (Boolean.TRUE.equals(SKIP_STACKING_ON_SPAWN.get())) {
            return;
        }

        if (!canStack(entity)) {
            return;
        }

        BigInteger initialAmount = BigInteger.ONE;
        if (entity.getPersistentDataContainer().has(Keys.INITIAL_STACK, PersistentDataType.STRING)) {
            String configuredAmount = entity.getPersistentDataContainer().get(Keys.INITIAL_STACK, PersistentDataType.STRING);
            entity.getPersistentDataContainer().remove(Keys.INITIAL_STACK);
            try {
                BigInteger parsedAmount = new BigInteger(configuredAmount);
                if (parsedAmount.signum() > 0) {
                    initialAmount = parsedAmount;
                }

            } catch (NumberFormatException ignored) {
            }
        }

        // Create initial stack immediately to handle amounts > 1
        if (initialAmount.compareTo(BigInteger.ONE) > 0) {
            createStack(entity, initialAmount);
        }

        if (!mobConfig.isInstantStacking()) {
            return;
        }

        // Check for nearby entities of the same type
        Collection<Entity> nearbyEntities = MobStackCandidates.around(entity, mobConfig);

        if (initialAmount.equals(BigInteger.ONE) && mobConfig.getMinimumStackAmount() > 2) {
            BigInteger available = initialAmount;
            for (Entity nearby : nearbyEntities) {
                if (nearby instanceof LivingEntity living && canStack(living) && isSimilar(entity, living)) {
                    StackedEntity stack = getStackedEntity(living);
                    available = available.add(stack == null ? BigInteger.ONE : stack.getAmount());
                }
            }
            if (available.compareTo(BigInteger.valueOf(mobConfig.getMinimumStackAmount())) < 0) {
                return;
            }
        }

        for (Entity nearby : nearbyEntities) {
            if (!(nearby instanceof LivingEntity livingNear) || !SchedulerUtils.isOwnedByCurrentRegion(livingNear)
                    || !canStack(livingNear)) {
                continue;
            }

            if (nearby.getType().equals(entity.getType()) && !nearby.getUniqueId().equals(entity.getUniqueId())) {
                LivingEntity survivor = selectSurvivor(entity, livingNear);
                LivingEntity consumed = survivor == entity ? livingNear : entity;

                if (mergeStack(survivor, consumed)) {
                    if (!entity.isValid() || entity.isDead()) {
                        return;
                    }
                }
            }
        }
    }

    public boolean canSpawningEntityStack(@NotNull LivingEntity entity) {
        requireEntityOwner(entity);
        return PreSpawnStackHandler.canSpawningEntityStack(entity, mobConfig, mobsConfig, this);
    }

    @Override
    public boolean tryPreStackSpawn(@NotNull LivingEntity spawningEntity) {
        requireEntityOwner(spawningEntity);
        return PreSpawnStackHandler.tryPreStackSpawn(spawningEntity, this, mobConfig);
    }


    public LivingEntity selectSurvivor(LivingEntity source, LivingEntity target) {
        requireEntityOwner(source);
        requireEntityOwner(target);
        if (canFly(source) && mobConfig.isStackFlyingDownwards()) {
            int height = Double.compare(source.getLocation().getY(), target.getLocation().getY());
            if (height != 0) {
                return height < 0 ? source : target;
            }
        }
        return switch (mobConfig.getMergeMethod()) {
            case OLDEST -> source.getTicksLived() > target.getTicksLived() ? source : target;
            case YOUNGEST -> source.getTicksLived() < target.getTicksLived() ? source : target;
            case DEFAULT -> target;
        };
    }

    public boolean canFly(LivingEntity entity) {
        return MobSimilarityEvaluator.canFly(entity);
    }

    public boolean isOnGroundOrSurface(LivingEntity entity) {
        return MobSimilarityEvaluator.isOnGroundOrSurface(entity);
    }

    @Override
    public void updateName(StackedEntity stackedEntity) {
        requireEntityOwner(stackedEntity.getHostEntity());
        MobNameDisplayHandler.updateName(stackedEntity, mobConfig, mobsConfig);
    }

    public void updateNameThrottled(StackedEntity targetStack) {
        MobNameDisplayHandler.updateNameThrottled(targetStack, mobConfig, mobsConfig, lastNameUpdateTick, pendingNameUpdate, this);
    }


    @Override
    public boolean isSimilar(@NotNull LivingEntity le1, @NotNull LivingEntity le2) {
        requireEntityOwner(le1);
        requireEntityOwner(le2);
        return MobSimilarityEvaluator.isSimilar(le1, le2, mobConfig);
    }

    private void requireEntityOwner(LivingEntity entity) {
        SchedulerUtils.requireOwnedByCurrentRegion(entity, "Stacked entity operations");
    }
}
