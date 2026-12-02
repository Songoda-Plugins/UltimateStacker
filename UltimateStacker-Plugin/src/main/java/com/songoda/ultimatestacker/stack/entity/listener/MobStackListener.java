package com.songoda.ultimatestacker.stack.entity.listener;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.core.vinject.annotation.RegisterListener;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.modules.loot.LootContext;
import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import com.songoda.ultimatestacker.api.modules.loot.PlayerLootSnapshot;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntity;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntityManager;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemManager;
import com.songoda.ultimatestacker.config.ItemConfig;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.config.MobsConfig;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.config.item.MobSetting;
import com.songoda.ultimatestacker.loot.evaluator.PlayerLootSnapshotService;
import com.songoda.ultimatestacker.stack.entity.StackedEntityImpl;
import com.songoda.ultimatestacker.stack.entity.StackedEntityManagerImpl;
import com.songoda.ultimatestacker.stack.entity.breed.MobBreedSplitHandler;
import com.songoda.ultimatestacker.stack.entity.breed.StackBreedCooldownRegistry;
import com.songoda.ultimatestacker.stack.entity.death.MobDeathHandler;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerMobEffects;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Breedable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Sheep;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTeleportEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.math.BigInteger;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@RegisterListener
public class MobStackListener implements Listener {

    private final Map<CreatureSpawnEvent, LivingEntity> pendingCreatureSpawns = new ConcurrentHashMap<>();

    @Inject
    private MobConfig mobConfig;

    @Inject
    private ItemConfig itemConfig;

    @Inject
    private StackedEntityManager mobStackerService;

    @Inject
    private StackedItemManager itemStackerService;

    @Inject
    private LootManager mobLootService;

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private MobsConfig mobsConfig;

    @Inject
    private StackBreedCooldownRegistry stackBreedCooldownRegistry;

    @Inject
    private PlayerLootSnapshotService playerLootSnapshotService;



    @EventHandler(priority = EventPriority.HIGH)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (event.isCancelled()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        if (!SchedulerUtils.isOwnedByCurrentRegion(entity)) {
            return;
        }

        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.SPAWNER) {
            if (!entity.getPersistentDataContainer().has(Keys.SPAWNER_MOB, PersistentDataType.BYTE)) {
                entity.getPersistentDataContainer().set(Keys.SPAWNER_MOB, PersistentDataType.BYTE, (byte) 1);
            }
            SpawnerMobEffects.applyIfSpawnerMob(entity, spawnerConfig);
        }

        if (!mobConfig.isEnabled() || mobConfig.isWorldDisabled(entity.getWorld().getName())) {
            return;
        }

        // Always tag the spawn reason for easier lookup later
        // This covers NATURAL, CHUNK_GEN, etc.
        entity.getPersistentDataContainer().set(Keys.SPAWN_REASON, PersistentDataType.STRING, event.getSpawnReason().name());

        // Internal split/spawn operations depend on this synchronous marker. Capture it before
        // deferring because the ThreadLocal is cleared as soon as spawnEntity returns.
        if (Boolean.TRUE.equals(StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.get())) {
            return;
        }

        if (!mobStackerService.isEntityTypeEnabledForStacking(entity.getType())) {
            return;
        }

        if (mobConfig.isInstantStacking()) {
            if (mobStackerService.tryPreStackSpawn(entity)) {
                event.setCancelled(true);
                return;
            }

            BigInteger initialAmount = BigInteger.ONE;
            if (entity.getPersistentDataContainer().has(Keys.INITIAL_STACK, PersistentDataType.STRING)) {
                String configuredAmount = entity.getPersistentDataContainer().get(Keys.INITIAL_STACK, PersistentDataType.STRING);
                entity.getPersistentDataContainer().remove(Keys.INITIAL_STACK);
                try {
                    BigInteger parsed = new BigInteger(configuredAmount);
                    if (parsed.signum() > 0) {
                        initialAmount = parsed;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            mobStackerService.createStack(entity, initialAmount);
        }

        if (mobConfig.isInstantStacking() || entity.getPersistentDataContainer().has(Keys.INITIAL_STACK, PersistentDataType.STRING)) {
            pendingCreatureSpawns.put(event, entity);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCreatureSpawnMonitor(CreatureSpawnEvent event) {
        LivingEntity entity = pendingCreatureSpawns.remove(event);
        if (entity == null || event.isCancelled()) {
            return;
        }

        SchedulerUtils.runEntityTaskLater(UltimateStacker.getInstance(), entity, () -> {
            if (!mobConfig.isEnabled() || !SchedulerUtils.isOwnedByCurrentRegion(entity) || !entity.isValid() || entity.isDead()) {
                return;
            }
            // A duplicate spawn notification or deferred callback must not reset an already
            // initialized/custom stack back to one.
            if (entity.getPersistentDataContainer().has(Keys.STACK_AMOUNT, PersistentDataType.STRING)) {
                return;
            }
            mobStackerService.handleEntitySpawn(entity);
        }, 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        Entity victim = event.getEntity();
        if (!SchedulerUtils.isOwnedByCurrentRegion(victim)) {
            return;
        }

        UUID attackerId = null;
        PlayerLootSnapshot lootSnapshot = PlayerLootSnapshot.EMPTY;
        String damageSourceType = "UNKNOWN";
        if (damager instanceof Player player) {
            PlayerLootSnapshotService.PlayerCombatSnapshot playerSnapshot = playerLootSnapshotService.getPlayerSnapshot(player);
            attackerId = playerSnapshot.playerId();
            lootSnapshot = playerSnapshot.lootSnapshot();
            damageSourceType = EntityType.PLAYER.name();
        } else if (damager instanceof Projectile projectile) {
            PlayerLootSnapshotService.ProjectileSourceSnapshot projectileSnapshot = playerLootSnapshotService.getProjectileSource(projectile.getUniqueId());
            if (projectileSnapshot != null) {
                if (EntityType.PLAYER.name().equals(projectileSnapshot.damageSourceType())) {
                    attackerId = projectileSnapshot.shooterId();
                    lootSnapshot = attackerId == null
                            ? PlayerLootSnapshot.EMPTY
                            : playerLootSnapshotService.getSnapshot(attackerId);
                } else {
                    lootSnapshot = projectileSnapshot.lootSnapshot();
                }
                damageSourceType = projectileSnapshot.damageSourceType();
            } else {
                damageSourceType = "PROJECTILE";
            }
        } else {
            damageSourceType = playerLootSnapshotService.getEntityDamageSource(damager);
        }

        if (attackerId != null) {
            victim.getPersistentDataContainer().set(Keys.LAST_PLAYER_DAMAGER, PersistentDataType.STRING, attackerId.toString());
            victim.getPersistentDataContainer().set(Keys.LAST_PLAYER_KILLER, PersistentDataType.STRING, attackerId.toString());
            victim.getPersistentDataContainer().set(Keys.LAST_PLAYER_LOOTING, PersistentDataType.INTEGER, lootSnapshot.lootingLevel());
            victim.getPersistentDataContainer().set(Keys.LAST_PLAYER_FIRE_ASPECT, PersistentDataType.INTEGER, lootSnapshot.fireAspectLevel());
            victim.getPersistentDataContainer().set(Keys.LAST_PLAYER_KNOCKBACK, PersistentDataType.INTEGER, lootSnapshot.knockbackLevel());
        } else {
            victim.getPersistentDataContainer().remove(Keys.LAST_PLAYER_KILLER);
        }
        victim.getPersistentDataContainer().set(
                Keys.LAST_DAMAGE_CAUSE_ENTITY,
                PersistentDataType.STRING,
                damageSourceType
        );

        if (!(victim instanceof LivingEntity livingVictim) || attackerId == null) {
            return;
        }
        MobSetting mobSetting = mobsConfig.getSettings(livingVictim.getType());
        boolean killsWholeStack = mobConfig.isInstaKill(event.getCause(), true)
                || mobConfig.isKillWholeStackOnDeath()
                || mobSetting != null && mobSetting.isKillWholeStack();
        StackedEntity stackedEntity = mobStackerService.getStackedEntity(livingVictim);
        if (stackedEntity == null) {
            return;
        }
        if (mobConfig.isRealisticWeaponDamage() && killsWholeStack && event.getFinalDamage() >= livingVictim.getHealth()) {
            playerLootSnapshotService.requestWeaponDamage(attackerId, stackedEntity.getAmount());
        }
        if (mobConfig.isDisableKnockback() && lootSnapshot.knockbackLevel() == 0) {
            SchedulerUtils.runEntityTask(UltimateStacker.getInstance(), livingVictim, () -> {
                if (livingVictim.isValid() && !livingVictim.isDead()) {
                    livingVictim.setVelocity(new Vector());
                }
            });
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onStackedMobShear(PlayerShearEntityEvent event) {
        if (!mobConfig.isEnabled() || !mobConfig.isShearInOneClick()) {
            return;
        }

        if (!(event.getEntity() instanceof LivingEntity entity)) {
            return;
        }
        if (!SchedulerUtils.isOwnedByCurrentRegion(entity)) {
            return;
        }
        EntityType type = entity.getType();
        String splitCheck = switch (type) {
            case SHEEP -> "SHEEP_SHEAR";
            case MUSHROOM_COW -> "MUSHROOM_SHEAR";
            case SNOWMAN -> "SNOWMAN_DERP";
            default -> null;
        };
        if (splitCheck == null || !mobConfig.isSplitCheckEnabled(splitCheck)) {
            return;
        }

        StackedEntityImpl stack = (StackedEntityImpl) mobStackerService.getStackedEntity(entity);
        if (stack == null || stack.getAmount().compareTo(BigInteger.ONE) <= 0) {
            return;
        }

        BigInteger extras = stack.getAmount().subtract(BigInteger.ONE);
        Material dropType;
        int perMobAmount;
        if (type == EntityType.SHEEP) {
            Sheep sheep = (Sheep) entity;
            dropType = Material.valueOf(sheep.getColor().name() + "_WOOL");
            perMobAmount = -1;
        } else if (type == EntityType.MUSHROOM_COW) {
            MushroomCow cow = (MushroomCow) entity;
            dropType = cow.getVariant() == MushroomCow.Variant.BROWN ? Material.BROWN_MUSHROOM : Material.RED_MUSHROOM;
            perMobAmount = 5;
        } else {
            return;
        }

        int count = extras.min(BigInteger.valueOf(10000)).intValue();
        for (int i = 0; i < count; i++) {
            int amount = perMobAmount < 0 ? ThreadLocalRandom.current().nextInt(1, 3) : perMobAmount;
            entity.getWorld().dropItemNaturally(entity.getLocation(), new ItemStack(dropType, amount));
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDeath(EntityDeathEvent event) {
        MobDeathHandler.handleEntityDeath(
                event,
                mobConfig,
                itemConfig,
                mobsConfig,
                mobStackerService,
                itemStackerService,
                mobLootService,
                spawnerConfig,
                stackBreedCooldownRegistry,
                playerLootSnapshotService
        );
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onStackedMobBreedSplit(PlayerInteractEntityEvent event) {
        MobBreedSplitHandler.handleBreedSplit(
                event,
                mobConfig,
                mobsConfig,
                mobStackerService,
                stackBreedCooldownRegistry,
                spawnerConfig
        );
    }


    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {

        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Entity target = event.getRightClicked();
        if (!(target instanceof LivingEntity livingTarget)) {
            return;
        }

        Player player = event.getPlayer();
        if (!SchedulerUtils.isOwnedByCurrentRegion(player)
                || !SchedulerUtils.isOwnedByCurrentRegion(livingTarget)) {
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();

        if (item.getType() == Material.NAME_TAG && item.hasItemMeta()) {
            if (hasItemName(item)) {
                // Player is naming the entity
                livingTarget.getPersistentDataContainer().set(
                        Keys.CUSTOM_NAMED,
                        PersistentDataType.BYTE,
                        (byte) 1
                );
            }
        }
    }

    private boolean hasItemName(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        boolean displayName = meta != null && meta.hasDisplayName();

        //Try reflection for hasItemName for newer versions
        boolean itemName = false;
        try {
            itemName = (boolean) ItemMeta.class.getMethod("hasItemName").invoke(meta);
        } catch (Exception e) {
            // Method doesn't exist, ignore
        }
        return displayName || itemName;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityTeleport(EntityTeleportEvent event) {
        if (!spawnerConfig.isEnabled() || !spawnerConfig.isDisableEndermanTeleport()) {
            return;
        }

        if (event.getEntityType() != EntityType.ENDERMAN) {
            return;
        }

        if (!SchedulerUtils.isOwnedByCurrentRegion(event.getEntity())) {
            return;
        }

        if (event.getEntity().getPersistentDataContainer().has(Keys.SPAWNER_MOB, PersistentDataType.BYTE)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        if (!spawnerConfig.isEnabled() || !spawnerConfig.isDisableEndermanPickup()) {
            return;
        }

        if (event.getEntityType() != EntityType.ENDERMAN) {
            return;
        }

        if (!SchedulerUtils.isOwnedByCurrentRegion(event.getEntity())) {
            return;
        }

        if (event.getEntity().getPersistentDataContainer().has(Keys.SPAWNER_MOB, PersistentDataType.BYTE)) {
            event.setCancelled(true);
        }
    }
}

