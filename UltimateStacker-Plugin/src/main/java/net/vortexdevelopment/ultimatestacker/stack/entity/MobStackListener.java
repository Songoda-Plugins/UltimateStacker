package net.vortexdevelopment.ultimatestacker.stack.entity;

import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.core.compatibility.entity.CompatibleEntity;
import com.songoda.core.compatibility.entity.impl.CompatibleFrog;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.core.vinject.annotation.RegisterListener;
import net.vortexdevelopment.ultimatestacker.api.modules.loot.LootManager;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.entity.StackedEntityManager;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.item.StackedItemManager;
import net.vortexdevelopment.ultimatestacker.config.MobConfig;
import net.vortexdevelopment.ultimatestacker.config.ItemConfig;
import net.vortexdevelopment.ultimatestacker.api.common.Keys;
import net.vortexdevelopment.ultimatestacker.config.MobsConfig;
import net.vortexdevelopment.ultimatestacker.config.SpawnerConfig;
import net.vortexdevelopment.ultimatestacker.stack.spawner.SpawnerMobEffects;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTeleportEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

import org.bukkit.GameMode;
import org.bukkit.entity.*;
import java.math.BigInteger;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RegisterListener
public class MobStackListener implements Listener {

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

    @EventHandler(priority = EventPriority.HIGH)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (!mobConfig.isEnabled()) {
            return;
        }

        // Always tag the spawn reason for easier lookup later
        // This covers NATURAL, CHUNK_GEN, etc.
        event.getEntity().getPersistentDataContainer().set(Keys.SPAWN_REASON, PersistentDataType.STRING, event.getSpawnReason().name());

        // Support for 3rd party spawner plugins that use the SPAWNER spawn reason
        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.SPAWNER) {
            if (!event.getEntity().getPersistentDataContainer().has(Keys.SPAWNER_MOB, PersistentDataType.BYTE)) {
                event.getEntity().getPersistentDataContainer().set(Keys.SPAWNER_MOB, PersistentDataType.BYTE, (byte) 1);
            }
        }

        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CUSTOM) {
            // Check if it's our custom spawned stack
            if (!event.getEntity().getPersistentDataContainer().has(Keys.INITIAL_STACK, PersistentDataType.STRING)) {
                return;
            }
        }

        mobStackerService.handleEntitySpawn(event.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamage(org.bukkit.event.entity.EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        Entity victim = event.getEntity();
        
        Player player = null;
        if (damager instanceof Player) {
            player = (Player) damager;
        } else if (damager instanceof org.bukkit.entity.Projectile projectile && projectile.getShooter() instanceof Player) {
            player = (Player) projectile.getShooter();
        }

        if (player != null) {
            victim.getPersistentDataContainer().set(
                Keys.LAST_PLAYER_DAMAGER,
                PersistentDataType.STRING,
                player.getUniqueId().toString()
            );
        }

        // Track last damage cause entity type for special conditions
        EntityType type = damager.getType();
        if (damager instanceof org.bukkit.entity.Projectile proj && proj.getShooter() instanceof Entity shooter) {
            type = shooter.getType();
        }
        
        // Special check for charged creeper and frogs
        String typeString = type.name();
        if (damager instanceof org.bukkit.entity.Creeper creeper && creeper.isPowered()) {
            typeString = "CHARGED_CREEPER";
        } else if (CompatibleEntity.FROG.isEntity(damager)) {
            CompatibleFrog frog = new CompatibleFrog(damager);
            typeString = "FROG_" + frog.getVariant().toString();
        }

        victim.getPersistentDataContainer().set(
            Keys.LAST_DAMAGE_CAUSE_ENTITY,
            PersistentDataType.STRING,
            typeString
        );
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDeath(EntityDeathEvent event) {
        if (!mobConfig.isEnabled()) {
            return;
        }

        LivingEntity entity = event.getEntity();
        StackedEntityImpl stackedEntity = (StackedEntityImpl) mobStackerService.getStackedEntity(entity);
        BigInteger fullStackAmount = stackedEntity != null ? stackedEntity.getAmount() : BigInteger.ONE;

        // Check if player killed it
        boolean playerKilled = false;
        boolean playerDamaged = false;
        Player killer = entity.getKiller();

        if (killer != null) {
            playerKilled = true;
            playerDamaged = true;
        } else {
            // Check PDC for last player damager
            String lastDamagerUuid = entity.getPersistentDataContainer().get(
                Keys.LAST_PLAYER_DAMAGER,
                PersistentDataType.STRING
            );
            if (lastDamagerUuid != null) {
                killer = org.bukkit.Bukkit.getPlayer(java.util.UUID.fromString(lastDamagerUuid));
                playerDamaged = true;
                // Respect the toggle for player damage counting as player kill
                playerKilled = mobConfig.isPlayerKillIfDamagedByPlayer();
            }
        }

        // Get death cause
        EntityDamageEvent lastDamage = entity.getLastDamageCause();
        DamageCause cause = (lastDamage != null) ? lastDamage.getCause() : DamageCause.CUSTOM;

        // Check for instakill
        boolean isInstaKill = mobConfig.isInstaKill(cause, playerKilled);
        BigInteger amountToProcess = isInstaKill ? fullStackAmount : BigInteger.ONE;

        // Get death cause entity from PDC
        String deathCauseEntity = entity.getPersistentDataContainer().get(
            Keys.LAST_DAMAGE_CAUSE_ENTITY,
            PersistentDataType.STRING
        );

        boolean tempCustomLootEnabled = mobConfig.isCustomLootEnabled();
        if (tempCustomLootEnabled) {
            net.vortexdevelopment.ultimatestacker.config.item.MobSetting setting = mobsConfig.getSettings(entity.getType());
            if (setting != null && !setting.isCustomLootEnabled()) {
                tempCustomLootEnabled = false;
            }
        }

        // Generate custom loot
        Map<ItemStack, BigInteger> customDrops = new java.util.HashMap<>();
        if (tempCustomLootEnabled) {
            customDrops = mobLootService.generateLoot(
                    entity,
                    entity.getType(),
                    amountToProcess,
                    killer,
                    playerKilled,
                    playerDamaged,
                    deathCauseEntity
            );
        }

        // Scale experience
        BigInteger totalExp = mobLootService.generateExp(
                entity,
                entity.getType(),
                amountToProcess,
                killer,
                event.getDroppedExp()
        );
        event.setDroppedExp((int) Math.min(totalExp.longValue(), Integer.MAX_VALUE));

        // Always clear vanilla drops and use custom if it's not empty, 
        // OR if a custom loot table is defined AND not empty
        boolean hasCustomTable = false;
        if (tempCustomLootEnabled) {
            Object tableObj = mobLootService.getLootTable(entity.getType());
            hasCustomTable = tableObj instanceof net.vortexdevelopment.ultimatestacker.loot.LootTable && !((net.vortexdevelopment.ultimatestacker.loot.LootTable) tableObj).isEmpty();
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
                        int amount = (int) Math.min(total.longValue(), 64);
                        ItemStack drop = base.clone();
                        drop.setAmount(amount);
                        event.getDrops().add(drop);
                        total = total.subtract(BigInteger.valueOf(amount));
                        if (total.compareTo(BigInteger.ZERO) > 0 && total.longValue() < 0) break; // sanity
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
            
            // Apply stack amount
            mobStackerService.createStack(survivor, remainder);
            
            // Copy relevant PDC data and entity state
            MobEntityStateCopy.copyPersistentData(entity, survivor);
            MobEntityStateCopy.copyEntityAttributes(entity, (LivingEntity) survivor);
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

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onStackedMobBreedSplit(PlayerInteractEntityEvent event) {
        if (!mobConfig.isEnabled() || !mobConfig.isBreedSplitEnabled()) {
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Entity target = event.getRightClicked();
        if (!(target instanceof LivingEntity livingTarget)) {
            return;
        }
        if (!(livingTarget instanceof Ageable ageable) || !ageable.isAdult()) {
            return;
        }
        if (livingTarget instanceof Breedable breedable && !breedable.canBreed()) {
            return;
        }

        StackedEntityImpl stack = (StackedEntityImpl) mobStackerService.getStackedEntity(livingTarget);
        if (stack == null || stack.getAmount().compareTo(BigInteger.ONE) <= 0) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (!AnimalBreedItems.isBreedItem(livingTarget, item)) {
            return;
        }

        if (mobConfig.isBreedSplitTrackStackCooldowns()) {
            long now = livingTarget.getWorld().getFullTime();
            if (stackBreedCooldownRegistry.isFullStackOnBreedCooldown(stack.getAmount(), livingTarget.getUniqueId(), now)) {
                event.setCancelled(true);
                long waitTicks = stackBreedCooldownRegistry.shortestRemainingWaitTicks(livingTarget.getUniqueId(), now);
                double sec = waitTicks / 20.0;
                Lang.send(player, "Mobs.Breed Stack All Cooling",
                        new MiniMessagePlaceholder("seconds", String.format("%.1f", sec)));
                return;
            }
        }

        if (mobConfig.isBreedSplitNearbyLimitEnabled()) {
            int cap = mobConfig.getBreedSplitNearbyMaxEntities();
            double r = mobConfig.getBreedSplitNearbyLimitRadius();
            if (cap > 0 && r >= 0) {
                int nearbyCount = countSameTypeNearby(livingTarget, livingTarget.getType(), r);
                if (nearbyCount >= cap) {
                    event.setCancelled(true);
                    Lang.send(player, "Mobs.Breed Nearby Limit",
                            new MiniMessagePlaceholder("type", mobsConfig.getDisplayName(livingTarget.getType())),
                            new MiniMessagePlaceholder("count", String.valueOf(nearbyCount)),
                            new MiniMessagePlaceholder("max", String.valueOf(cap)),
                            new MiniMessagePlaceholder("radius", String.valueOf(r)));
                    return;
                }
            }
        }

        event.setCancelled(true);

        if (player.getGameMode() != GameMode.CREATIVE) {
            if (item.getType() == Material.TROPICAL_FISH_BUCKET) {
                item.setType(Material.WATER_BUCKET);
                item.setAmount(1);
            } else if (item.getAmount() > 0) {
                item.setAmount(item.getAmount() - 1);
            }
        }

        stack.removeAmount(BigInteger.ONE);

        var rng = ThreadLocalRandom.current();
        org.bukkit.Location loc = livingTarget.getLocation().clone().add(rng.nextDouble(-0.35, 0.35), 0.02, rng.nextDouble(-0.35, 0.35));
        LivingEntity split;
        try {
            StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.set(true);
            split = (LivingEntity) livingTarget.getWorld().spawnEntity(loc, livingTarget.getType());
        } finally {
            StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.set(false);
        }
        MobEntityStateCopy.copyPersistentData(livingTarget, split);
        MobEntityStateCopy.copyEntityAttributes(livingTarget, split);
        SpawnerMobEffects.applyIfSpawnerMob(split, spawnerConfig);
        split.getPersistentDataContainer().remove(Keys.STACK_SESSION);
        livingTarget.getPersistentDataContainer().remove(Keys.STACK_SESSION);

        if (livingTarget instanceof Animals original) {
            original.setLoveModeTicks(0);
        }
        if (split instanceof Animals lover) {
            lover.setLoveModeTicks(600);
        }

        mobStackerService.createStack(split, BigInteger.ONE);
        mobStackerService.updateName(mobStackerService.getStackedEntity(livingTarget));

        split.getPersistentDataContainer().set(Keys.BREED_SPLIT_PRODUCT, PersistentDataType.BYTE, (byte) 1);

        long now = livingTarget.getWorld().getFullTime();
        long until = now + Math.max(0L, mobConfig.getBreedSplitCooldownTicks());
        if (until > now) {
            split.getPersistentDataContainer().set(Keys.BREED_NO_MERGE_UNTIL, PersistentDataType.LONG, until);
        }
    }

    private static int countSameTypeNearby(LivingEntity center, EntityType type, double radius) {
        // getNearbyEntities does not include the center entity
        int n = center.getType() == type && center.isValid() && !center.isDead() ? 1 : 0;
        Collection<Entity> nearby = center.getNearbyEntities(radius, radius, radius);
        for (Entity e : nearby) {
            if (e.getType() != type || !(e instanceof LivingEntity living) || living.isDead()) {
                continue;
            }
            if (e.getUniqueId().equals(center.getUniqueId())) {
                continue;
            }
            n++;
        }
        return n;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {

        if (event.getHand() != EquipmentSlot.HAND) return;

        Entity target = event.getRightClicked();
        if (!(target instanceof LivingEntity livingTarget)) return;

        Player player = event.getPlayer();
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
        if (item == null || !item.hasItemMeta()) return false;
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

        if (event.getEntity().getPersistentDataContainer().has(Keys.SPAWNER_MOB, PersistentDataType.BYTE)) {
            event.setCancelled(true);
        }
    }
}
