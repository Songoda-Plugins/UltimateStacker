package com.songoda.ultimatestacker.loot.evaluator;

import com.songoda.core.compatibility.ServerProject;
import com.songoda.core.compatibility.entity.CompatibleEntity;
import com.songoda.core.compatibility.entity.impl.CompatibleFrog;
import com.songoda.core.compatibility.folia.SchedulerTask;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.vinject.annotation.RegisterListener;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.modules.loot.PlayerLootSnapshot;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.annotation.lifecycle.OnDestroy;
import net.vortexdevelopment.vinject.annotation.lifecycle.PostConstruct;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreeperPowerEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import java.math.BigInteger;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Captures player-owned combat state on each player's entity scheduler.
 */
@RegisterListener
@Component
public final class PlayerLootSnapshotService implements Listener {

    private final ConcurrentMap<UUID, PlayerLootSnapshot> snapshots = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, TimedPlayerLootSnapshot> offlineSnapshots = new ConcurrentHashMap<>();
    private final Map<Player, UUID> playerIds = Collections.synchronizedMap(new IdentityHashMap<>());
    private final ConcurrentMap<UUID, SchedulerTask> refreshTasks = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, ProjectileSourceSnapshot> projectileSources = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, EntitySourceSnapshot> entitySourceTypes = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, PendingWeaponDamage> pendingWeaponDamage = new ConcurrentHashMap<>();
    private final Enchantment lootingEnchantment = getLootingEnchantment();
    private final AtomicBoolean cacheCleanupStarted = new AtomicBoolean();
    private SchedulerTask cacheCleanupTask;

    @PostConstruct
    public void startTrackingOnlinePlayers() {
        ensureCacheCleanup();
        for (Player player : Bukkit.getOnlinePlayers()) {
            startTracking(player);
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        startTracking(event.getPlayer());
    }

    private void startTracking(Player player) {
        Runnable captureAndSchedule = () -> {
            if (!player.isOnline()) {
                return;
            }
            UUID playerId = player.getUniqueId();
            offlineSnapshots.remove(playerId);
            playerIds.put(player, playerId);
            capture(player, playerId);
            SchedulerTask task = SchedulerUtils.runEntityTaskTimer(UltimateStacker.getInstance(), player, () -> {
                if (player.isOnline()) {
                    applyPendingWeaponDamage(player, playerId);
                    capture(player, playerId);
                } else {
                    snapshots.remove(playerId);
                }
            }, 1L, 1L);
            SchedulerTask previous = refreshTasks.put(playerId, task);
            if (previous != null) {
                SchedulerUtils.cancelTask(previous);
            }
        };
        if (ServerProject.isFolia()) {
            SchedulerUtils.runEntityTask(UltimateStacker.getInstance(), player, captureAndSchedule);
        } else {
            captureAndSchedule.run();
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID playerId = playerIds.remove(player);
        if (playerId == null) {
            return;
        }
        PlayerLootSnapshot snapshot = snapshots.remove(playerId);
        if (snapshot != null) {
            offlineSnapshots.put(playerId, new TimedPlayerLootSnapshot(snapshot, expiry()));
        }
        pendingWeaponDamage.remove(playerId);
        SchedulerTask task = refreshTasks.remove(playerId);
        if (task != null) {
            SchedulerUtils.cancelTask(task);
        }
    }

    public PlayerLootSnapshot getSnapshot(UUID playerId) {
        PlayerLootSnapshot snapshot = snapshots.get(playerId);
        if (snapshot != null) {
            return snapshot;
        }
        TimedPlayerLootSnapshot offlineSnapshot = offlineSnapshots.get(playerId);
        if (offlineSnapshot != null && offlineSnapshot.expiresAtMillis() < System.currentTimeMillis()) {
            offlineSnapshots.remove(playerId, offlineSnapshot);
            return PlayerLootSnapshot.EMPTY;
        }
        return offlineSnapshot == null ? PlayerLootSnapshot.EMPTY : offlineSnapshot.snapshot();
    }

    public PlayerLootSnapshot getSnapshot(Player player) {
        return getPlayerSnapshot(player).lootSnapshot();
    }

    public PlayerCombatSnapshot getPlayerSnapshot(Player player) {
        if (player == null) {
            return new PlayerCombatSnapshot(null, PlayerLootSnapshot.EMPTY);
        }
        if (SchedulerUtils.isFolia()) {
            if (!SchedulerUtils.isOwnedByCurrentRegion(player)) {
                // Player identity and inventory belong to the player's region. Use values captured there.
                UUID playerId = playerIds.get(player);
                return playerId == null
                        ? new PlayerCombatSnapshot(null, PlayerLootSnapshot.EMPTY)
                        : new PlayerCombatSnapshot(playerId, getSnapshot(playerId));
            }
            UUID playerId = player.getUniqueId();
            PlayerLootSnapshot snapshot = capture(player);
            snapshots.put(playerId, snapshot);
            offlineSnapshots.remove(playerId);
            return new PlayerCombatSnapshot(playerId, snapshot);
        }
        return new PlayerCombatSnapshot(player.getUniqueId(), capture(player));
    }

    public ProjectileSourceSnapshot getProjectileSource(UUID projectileId) {
        ProjectileSourceSnapshot snapshot = projectileSources.get(projectileId);
        if (snapshot != null && snapshot.expiresAtMillis() < System.currentTimeMillis()) {
            projectileSources.remove(projectileId, snapshot);
            return null;
        }
        return snapshot;
    }

    public void requestWeaponDamage(UUID playerId, BigInteger amount) {
        if (amount.signum() > 0) {
            pendingWeaponDamage.compute(playerId, (id, pending) -> new PendingWeaponDamage(
                    pending == null ? amount : pending.amount().add(amount), expiry()));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        ensureCacheCleanup();
        Projectile projectile = event.getEntity();
        UUID projectileId = projectile.getUniqueId();
        long now = System.currentTimeMillis();
        projectileSources.entrySet().removeIf(entry -> entry.getValue().expiresAtMillis() < now);
        if (captureProjectileSource(projectile, projectileId)) {
            return;
        }
        SchedulerUtils.runEntityTask(UltimateStacker.getInstance(), projectile, () -> captureProjectileSource(projectile, projectileId));
    }

    private boolean captureProjectileSource(Projectile projectile, UUID projectileId) {
        if (SchedulerUtils.isFolia() && !SchedulerUtils.isOwnedByCurrentRegion(projectile)) {
            return false;
        }
        if (!(projectile.getShooter() instanceof Entity shooter)) {
            projectileSources.put(projectileId, new ProjectileSourceSnapshot(
                    null,
                    projectile.getType().name(),
                    PlayerLootSnapshot.EMPTY,
                    expiry()
            ));
            return true;
        }
        if (SchedulerUtils.isFolia() && !SchedulerUtils.isOwnedByCurrentRegion(shooter)) {
            if (shooter instanceof Player player) {
                UUID playerId = playerIds.get(player);
                if (playerId != null) {
                    projectileSources.put(projectileId, new ProjectileSourceSnapshot(
                            playerId,
                            EntityType.PLAYER.name(),
                            getSnapshot(playerId),
                            expiry()
                    ));
                    return true;
                }
            }
            SchedulerUtils.runEntityTask(UltimateStacker.getInstance(), shooter,
                    () -> captureProjectileSource(projectileId, shooter));
            return true;
        }
        captureProjectileSource(projectileId, shooter);
        return true;
    }

    private void captureProjectileSource(UUID projectileId, Entity shooter) {
        UUID shooterId = shooter.getUniqueId();
        String sourceType = getDamageSourceType(shooter);
        PlayerLootSnapshot lootSnapshot = PlayerLootSnapshot.EMPTY;
        if (shooter instanceof Player player) {
            lootSnapshot = capture(player);
            snapshots.put(shooterId, lootSnapshot);
            offlineSnapshots.remove(shooterId);
        }
        projectileSources.put(projectileId, new ProjectileSourceSnapshot(shooterId, sourceType, lootSnapshot, expiry()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        Entity entity = event.getEntity();
        if (!"FROG".equalsIgnoreCase(entity.getType().name())) {
            return;
        }
        ensureCacheCleanup();
        UUID entityId = entity.getUniqueId();
        SchedulerUtils.runEntityTask(UltimateStacker.getInstance(), entity, () -> {
            entitySourceTypes.put(entityId, new EntitySourceSnapshot(getDamageSourceType(entity), expiry()));
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onCreeperPower(CreeperPowerEvent event) {
        UUID entityId = event.getEntity().getUniqueId();
        entitySourceTypes.put(entityId, new EntitySourceSnapshot("CHARGED_CREEPER", expiry()));
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        entitySourceTypes.remove(event.getEntity().getUniqueId());
    }

    public String getEntityDamageSource(UUID entityId) {
        EntitySourceSnapshot snapshot = entitySourceTypes.get(entityId);
        if (snapshot != null && snapshot.expiresAtMillis() < System.currentTimeMillis()) {
            entitySourceTypes.remove(entityId, snapshot);
            return null;
        }
        return snapshot == null ? null : snapshot.damageSourceType();
    }

    public String getEntityDamageSource(Entity entity) {
        if (entity == null) {
            return "UNKNOWN";
        }
        String captured = getEntityDamageSource(entity.getUniqueId());
        if (captured != null) {
            return captured;
        }
        if (SchedulerUtils.isOwnedByCurrentRegion(entity)) {
            return getDamageSourceType(entity);
        }
        return entity.getType().name();
    }

    private void ensureCacheCleanup() {
        if (!cacheCleanupStarted.compareAndSet(false, true)) {
            return;
        }
        cacheCleanupTask = SchedulerUtils.runTaskTimerAsynchronously(UltimateStacker.getInstance(), () -> {
            long now = System.currentTimeMillis();
            projectileSources.entrySet().removeIf(entry -> entry.getValue().expiresAtMillis() < now);
            entitySourceTypes.entrySet().removeIf(entry -> entry.getValue().expiresAtMillis() < now);
            pendingWeaponDamage.entrySet().removeIf(entry -> entry.getValue().expiresAtMillis() < now);
            offlineSnapshots.entrySet().removeIf(entry -> entry.getValue().expiresAtMillis() < now);
        }, 1_200L, 1_200L);
    }

    private String getDamageSourceType(Entity source) {
        if (source instanceof Creeper creeper && creeper.isPowered()) {
            return "CHARGED_CREEPER";
        }
        if ("FROG".equalsIgnoreCase(source.getType().name()) && CompatibleEntity.FROG.isSupported()) {
            return "FROG_" + new CompatibleFrog(source).getVariant();
        }
        return source.getType().name();
    }

    private long expiry() {
        return System.currentTimeMillis() + 600_000L;
    }

    private void capture(Player player, UUID playerId) {
        snapshots.put(playerId, capture(player));
    }

    private PlayerLootSnapshot capture(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        return new PlayerLootSnapshot(
                enchantmentLevel(mainHand, lootingEnchantment),
                enchantmentLevel(mainHand, Enchantment.FIRE_ASPECT),
                enchantmentLevel(mainHand, Enchantment.KNOCKBACK)
        );
    }

    private void applyPendingWeaponDamage(Player player, UUID playerId) {
        PendingWeaponDamage pending = pendingWeaponDamage.remove(playerId);
        if (pending == null || pending.expiresAtMillis() < System.currentTimeMillis()
                || player.getGameMode() == GameMode.CREATIVE || pending.amount().compareTo(BigInteger.ONE) <= 0) {
            return;
        }
        BigInteger amount = pending.amount();
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (tool.getType().getMaxDurability() < 1 || !tool.hasItemMeta() || tool.getItemMeta().isUnbreakable()) {
            return;
        }
        int unbreaking = Math.max(0, tool.getEnchantmentLevel(Enchantment.DURABILITY));
        BigInteger[] wear = amount.divideAndRemainder(BigInteger.valueOf(unbreaking + 1L));
        int extraDamage = wear[0].min(BigInteger.valueOf(tool.getType().getMaxDurability())).intValue();
        if (extraDamage < tool.getType().getMaxDurability() && wear[1].signum() > 0
                && ThreadLocalRandom.current().nextInt(unbreaking + 1) < wear[1].intValue()) {
            extraDamage++;
        }
        if (extraDamage == 0) {
            return;
        }
        int damage = tool.getDurability() + extraDamage;
        if (damage >= tool.getType().getMaxDurability()) {
            player.getInventory().setItemInMainHand(null);
        } else {
            tool.setDurability((short) damage);
        }
    }

    private int enchantmentLevel(ItemStack item, Enchantment enchantment) {
        return enchantment == null ? 0 : item.getEnchantmentLevel(enchantment);
    }

    private Enchantment getLootingEnchantment() {
        try {
            return Enchantment.getByName("LOOTING");
        } catch (Exception exception) {
            try {
                return Enchantment.getByName("LOOT_BONUS_MOBS");
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    @OnDestroy
    public void onDestroy() {
        refreshTasks.values().forEach(SchedulerUtils::cancelTask);
        refreshTasks.clear();
        snapshots.clear();
        offlineSnapshots.clear();
        playerIds.clear();
        projectileSources.clear();
        entitySourceTypes.clear();
        pendingWeaponDamage.clear();
        if (cacheCleanupTask != null) {
            SchedulerUtils.cancelTask(cacheCleanupTask);
            cacheCleanupTask = null;
        }
    }

    public record ProjectileSourceSnapshot(UUID shooterId, String damageSourceType, PlayerLootSnapshot lootSnapshot,
                                           long expiresAtMillis) {
    }

    public record PlayerCombatSnapshot(UUID playerId, PlayerLootSnapshot lootSnapshot) {
    }

    private record TimedPlayerLootSnapshot(PlayerLootSnapshot snapshot, long expiresAtMillis) {
    }

    private record EntitySourceSnapshot(String damageSourceType, long expiresAtMillis) {
    }

    private record PendingWeaponDamage(BigInteger amount, long expiresAtMillis) {
    }
}
