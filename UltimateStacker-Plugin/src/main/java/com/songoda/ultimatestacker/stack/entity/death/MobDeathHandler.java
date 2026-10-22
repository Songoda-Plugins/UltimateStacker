package com.songoda.ultimatestacker.stack.entity.death;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.modules.loot.LootContext;
import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import com.songoda.ultimatestacker.api.modules.loot.PlayerLootSnapshot;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntityManager;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemManager;
import com.songoda.ultimatestacker.config.ItemConfig;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.config.MobsConfig;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.config.item.MobSetting;
import com.songoda.ultimatestacker.loot.evaluator.PlayerLootSnapshotService;
import com.songoda.ultimatestacker.stack.entity.StackedEntityImpl;
import com.songoda.ultimatestacker.stack.entity.breed.StackBreedCooldownRegistry;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerMobEffects;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigInteger;
import java.util.Map;
import java.util.UUID;

public final class MobDeathHandler {

    private MobDeathHandler() {
    }

    public static void handleEntityDeath(EntityDeathEvent event, MobConfig mobConfig, ItemConfig itemConfig,
                                         MobsConfig mobsConfig, StackedEntityManager mobStackerService,
                                         StackedItemManager itemStackerService, LootManager mobLootService,
                                         SpawnerConfig spawnerConfig, StackBreedCooldownRegistry stackBreedCooldownRegistry,
                                         PlayerLootSnapshotService playerLootSnapshotService) {
        if (!mobConfig.isEnabled()) {
            return;
        }

        LivingEntity entity = event.getEntity();
        if (!SchedulerUtils.isOwnedByCurrentRegion(entity)) {
            return;
        }

        StackedEntityImpl stackedEntity = (StackedEntityImpl) mobStackerService.getStackedEntity(entity);
        BigInteger fullStackAmount = stackedEntity != null ? stackedEntity.getAmount() : BigInteger.ONE;

        PlayerDamageContext playerDamage = getPlayerDamageContext(entity, mobConfig, playerLootSnapshotService);
        boolean playerKilled = playerDamage.playerKilled();
        boolean playerDamaged = playerDamage.playerDamaged();

        // Get death cause
        EntityDamageEvent lastDamage = entity.getLastDamageCause();
        DamageCause cause = (lastDamage != null) ? lastDamage.getCause() : DamageCause.CUSTOM;

        // Check for instakill
        MobSetting mobSetting = mobsConfig.getSettings(entity.getType());
        boolean isInstaKill = mobConfig.isInstaKill(cause, playerKilled)
                || mobConfig.isKillWholeStackOnDeath()
                || mobSetting != null && mobSetting.isKillWholeStack();
        BigInteger amountToProcess = isInstaKill ? fullStackAmount : BigInteger.ONE;

        boolean tempCustomLootEnabled = mobConfig.isCustomLootEnabled();
        if (tempCustomLootEnabled) {
            MobSetting setting = mobsConfig.getSettings(entity.getType());
            if (setting != null && !setting.isCustomLootEnabled()) {
                tempCustomLootEnabled = false;
            }
        }

        LootContext lootContext = LootContext.forEntity(entity)
                .stackAmount(amountToProcess)
                .playerKilled(playerKilled)
                .playerDamaged(playerDamaged)
                .killerSnapshot(playerDamage.lootSnapshot())
                .vanillaExperience(event.getDroppedExp())
                .build();

        // Generate custom loot
        Map<ItemStack, BigInteger> customDrops = new java.util.HashMap<>();
        if (tempCustomLootEnabled) {
            customDrops = mobLootService.generateLoot(lootContext);
        }

        // Scale experience
        BigInteger totalExp = mobLootService.generateExp(lootContext);
        event.setDroppedExp(isInstaKill && mobConfig.isNoExperienceForInstantKills()
                ? 0 : totalExp.max(BigInteger.ZERO).min(BigInteger.valueOf(Integer.MAX_VALUE)).intValue());

        // Always clear vanilla drops and use custom if it's not empty,
        // OR if a custom loot table is defined AND not empty
        boolean hasCustomTable = false;
        if (tempCustomLootEnabled) {
            hasCustomTable = !mobLootService.getLootTable(entity.getType()).isEmpty();
        }

        if (!customDrops.isEmpty() || hasCustomTable) {
            event.getDrops().clear();

            if (itemConfig.isEnabled()) {
                // Spawn as stacked items
                for (Map.Entry<ItemStack, BigInteger> entry : customDrops.entrySet()) {
                    itemStackerService.createStackedItem(entry.getKey(), entity.getLocation(), entry.getValue());
                }
            } else {
                // Not enabled, drop normally (split into max 64 stacks)
                for (Map.Entry<ItemStack, BigInteger> entry : customDrops.entrySet()) {
                    ItemStack base = entry.getKey();
                    BigInteger total = entry.getValue();

                    while (total.compareTo(BigInteger.ZERO) > 0) {
                        int amount = total.min(BigInteger.valueOf(64)).intValue();
                        ItemStack drop = base.clone();
                        drop.setAmount(amount);
                        event.getDrops().add(drop);
                        total = total.subtract(BigInteger.valueOf(amount));
                    }
                }
            }
        }

        LivingEntity stackSurvivor = null;
        // Handle remainder if not instakill
        if (!isInstaKill && fullStackAmount.compareTo(BigInteger.ONE) > 0) {
            BigInteger remainder = fullStackAmount.subtract(BigInteger.ONE);

            // Spawn the survivor
            LivingEntity survivor = (LivingEntity) entity.getWorld().spawnEntity(entity.getLocation(), entity.getType());
            stackSurvivor = survivor;

            // Copy relevant PDC data and entity state
            MobEntityStateCopy.copyPersistentData(entity, survivor);
            MobEntityStateCopy.copyEntityAttributes(entity, survivor);

            // Apply stack amount after copying the old name so the remainder gets its updated stack name.
            mobStackerService.createStack(survivor, remainder);
            SpawnerMobEffects.applyIfSpawnerMob(survivor, spawnerConfig);
        }

        if (mobConfig.isBreedSplitTrackStackCooldowns() && stackedEntity != null) {
            long now = entity.getWorld().getFullTime();
            if (stackSurvivor != null) {
                BigInteger survivorAmount = fullStackAmount.subtract(amountToProcess);
                stackBreedCooldownRegistry.onStackDeath(entity.getUniqueId(), amountToProcess, stackSurvivor.getUniqueId(), survivorAmount, now);
            } else {
                stackBreedCooldownRegistry.clear(entity.getUniqueId());
            }
        }

        // Remove from stack tracking
        mobStackerService.removeStack(entity);
    }

    public static PlayerDamageContext getPlayerDamageContext(LivingEntity entity, MobConfig mobConfig,
                                                            PlayerLootSnapshotService playerLootSnapshotService) {
        if (!SchedulerUtils.isFolia()) {
            Player killer = entity.getKiller();
            if (killer != null) {
                return new PlayerDamageContext(true, true, getCapturedLootSnapshot(entity, killer.getUniqueId(), playerLootSnapshotService));
            }
            String lastDamagerUuid = entity.getPersistentDataContainer().get(Keys.LAST_PLAYER_DAMAGER, PersistentDataType.STRING);
            UUID lastDamagerId = parsePlayerId(lastDamagerUuid);
            if (lastDamagerId == null) {
                return new PlayerDamageContext(false, false, PlayerLootSnapshot.EMPTY);
            }
            return new PlayerDamageContext(true, mobConfig.isPlayerKillIfDamagedByPlayer(), getCapturedLootSnapshot(entity, lastDamagerId, playerLootSnapshotService));
        }

        String lastDamagerUuid = entity.getPersistentDataContainer().get(
                Keys.LAST_PLAYER_DAMAGER,
                PersistentDataType.STRING
        );
        String lastPlayerKillerUuid = entity.getPersistentDataContainer().get(
                Keys.LAST_PLAYER_KILLER,
                PersistentDataType.STRING
        );
        UUID lastDamagerId = parsePlayerId(lastDamagerUuid);
        UUID killerId = parsePlayerId(lastPlayerKillerUuid);
        boolean playerDamaged = lastDamagerId != null;
        boolean playerKilled = killerId != null || playerDamaged && mobConfig.isPlayerKillIfDamagedByPlayer();
        UUID snapshotId = killerId != null ? killerId : lastDamagerId;
        return new PlayerDamageContext(playerDamaged, playerKilled,
                snapshotId == null ? PlayerLootSnapshot.EMPTY : getCapturedLootSnapshot(entity, snapshotId, playerLootSnapshotService));
    }

    private static PlayerLootSnapshot getCapturedLootSnapshot(LivingEntity entity, UUID playerId,
                                                             PlayerLootSnapshotService playerLootSnapshotService) {
        var data = entity.getPersistentDataContainer();
        Integer looting = data.get(Keys.LAST_PLAYER_LOOTING, PersistentDataType.INTEGER);
        Integer fireAspect = data.get(Keys.LAST_PLAYER_FIRE_ASPECT, PersistentDataType.INTEGER);
        Integer knockback = data.get(Keys.LAST_PLAYER_KNOCKBACK, PersistentDataType.INTEGER);
        if (looting != null && fireAspect != null && knockback != null) {
            return new PlayerLootSnapshot(looting, fireAspect, knockback);
        }
        return playerLootSnapshotService.getSnapshot(playerId);
    }

    public static UUID parsePlayerId(String value) {
        if (value == null) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public record PlayerDamageContext(boolean playerDamaged, boolean playerKilled,
                                      PlayerLootSnapshot lootSnapshot) {
    }
}
