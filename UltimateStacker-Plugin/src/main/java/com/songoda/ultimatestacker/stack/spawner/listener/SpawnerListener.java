package com.songoda.ultimatestacker.stack.spawner.listener;

import com.songoda.core.SongodaPlugin;
import com.songoda.core.compatibility.EnchantmentResolver;
import com.songoda.core.compatibility.ServerProject;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.core.vinject.annotation.RegisterListener;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.common.NaturalSpawnerNoPermissionBehavior;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntityManager;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawnerManager;
import com.songoda.ultimatestacker.stack.entity.StackedEntityManagerImpl;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.config.SpawnerTypeSetting;
import com.songoda.ultimatestacker.config.SpawnerTypesConfig;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerEggHandler;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerExplosionHandler;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerItemHandler;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerMobEffects;
import com.songoda.ultimatestacker.stack.spawner.gui.SpawnerUpgradeGui;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerImpl;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerManagerImpl;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigInteger;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

@RegisterListener
public class SpawnerListener implements Listener {

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private SpawnerTypesConfig spawnerTypesConfig;

    @Inject
    private StackedSpawnerManager spawnerService;

    @Inject
    private StackedSpawnerManagerImpl stackedSpawnerManagerImpl;

    @Inject
    private SpawnerItemHandler spawnerItemHandler;

    @Inject
    private SpawnerUpgradeGui spawnerUpgradeGui;

    @Inject
    private StackedEntityManager stackedEntityManager;

    static EntityType getSpawnEggEntityType(ItemStack item) {
        return SpawnerEggHandler.getSpawnEggEntityType(item);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Block block = event.getBlock();
        ItemStack item = event.getItemInHand();

        if (!spawnerConfig.isEnabled()) return;
        if (!SchedulerUtils.isOwnedByCurrentRegion(event.getPlayer(), block)) return;
        if (block.getType() != Material.SPAWNER) return;
        if (!item.hasItemMeta()) return;
        if (!SongodaPlugin.getInstance().getHookRegistry().canPlace(event.getPlayer(), block.getLocation())) {
            return;
        }

        PersistentDataContainer container = item.getItemMeta().getPersistentDataContainer();
        String typeName = container.get(Keys.SPAWNER_TYPE, PersistentDataType.STRING);
        if (typeName == null) {
            return;
        }

        try {
            EntityType type = EntityType.valueOf(typeName);
            if (block.getState() instanceof CreatureSpawner spawner) {
                spawner.setSpawnedType(type);
                spawner.update();
            }
        } catch (IllegalArgumentException ignored) {
            return; // Not a valid entity type
        }

        stackedSpawnerManagerImpl.createStackedSpawnerFromPlacementEvent(event);
    }

    private BigInteger getSpawnerItemAmount(PersistentDataContainer container) {
        return SpawnerItemHandler.getSpawnerItemAmount(container);
    }

    private void scheduleCancelledPlacementCleanup(BlockPlaceEvent event, StackedSpawner stackedSpawner) {
        Location location = stackedSpawner.getLocation();
        SchedulerUtils.runLocationTaskLater(UltimateStacker.getInstance(), location, () -> {
            if (event.isCancelled()) {
                stackedSpawnerManagerImpl.deleteStackedSpawnerWithRetry(stackedSpawner);
            }
        }, 1L);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!spawnerConfig.isEnabled()) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.SPAWNER || !SchedulerUtils.isOwnedByCurrentRegion(event.getPlayer(), block)) {
            return;
        }

        if (!SongodaPlugin.getInstance().getHookRegistry().canInteract(event.getPlayer(), block.getLocation())) {
            return;
        }

        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) {
            return;
        }

        if (item.getType() == Material.SPAWNER) {
            mergeSpawnerItem(event, block, item);
            return;
        }

        openSpawnerUpgradeGui(event, block, item);
    }

    private void mergeSpawnerItem(PlayerInteractEvent event, Block block, ItemStack item) {
        if (!(spawnerService.getStackedSpawner(block.getLocation()) instanceof StackedSpawnerImpl stackedSpawner)) {
            return;
        }

        Player player = event.getPlayer();
        if (player.hasPermission("ultimatestacker.spawner.nostack") && !player.isOp()) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        EntityType entityType = ((CreatureSpawner) block.getState()).getSpawnedType();
        if (!entityType.name().equals(getSpawnerItemTypeName(meta))) {
            return;
        }

        BigInteger amountPerItem = getSpawnerItemAmount(meta.getPersistentDataContainer());
        boolean addAll = player.isSneaking() && spawnerConfig.isSneakToAddAll();
        BigInteger totalInHand = amountPerItem.multiply(BigInteger.valueOf(addAll ? item.getAmount() : 1));
        BigInteger currentAmount = stackedSpawner.getAmount();
        BigInteger maxAmount = getMaximumStackSize(entityType);
        if (currentAmount.compareTo(maxAmount) >= 0) {
            Lang.send(player, "Spawners.Max Reached", new MiniMessagePlaceholder("max", maxAmount.toString()));
            event.setCancelled(true);
            return;
        }

        BigInteger amountToAdd = totalInHand.min(maxAmount.subtract(currentAmount));
        stackedSpawner.addAmount(amountToAdd);
        try {
            stackedSpawnerManagerImpl.saveSpawner(stackedSpawner);
        } catch (RuntimeException exception) {
            stackedSpawner.removeAmount(amountToAdd);
            event.setCancelled(true);
            UltimateStacker.getInstance().getLogger().log(Level.SEVERE,
                    "Failed to save a spawner stack update at " + block.getLocation() + ".", exception);
            return;
        }

        event.setCancelled(true);
        updateHeldSpawnerItems(player, item, entityType, amountPerItem, totalInHand.subtract(amountToAdd), addAll);
        spawnerService.updateHologram(stackedSpawner);
        Lang.send(player, "Spawners.Spawners Merged", new MiniMessagePlaceholder("amount", amountToAdd.toString()));
    }

    private String getSpawnerItemTypeName(ItemMeta meta) {
        PersistentDataContainer container = meta.getPersistentDataContainer();
        if (container.has(Keys.SPAWNER_TYPE, PersistentDataType.STRING)) {
            return container.get(Keys.SPAWNER_TYPE, PersistentDataType.STRING);
        }
        if (meta instanceof BlockStateMeta blockStateMeta && blockStateMeta.getBlockState() instanceof CreatureSpawner spawner) {
            return spawner.getSpawnedType().name();
        }
        return null;
    }

    private BigInteger getMaximumStackSize(EntityType entityType) {
        SpawnerTypeSetting typeSetting = spawnerTypesConfig.getSettings(entityType);
        int typeMaximum = typeSetting == null ? -1 : typeSetting.getMaxStackSize();
        return BigInteger.valueOf(typeMaximum > 0 ? typeMaximum : spawnerConfig.getMaxStackSize());
    }

    private void updateHeldSpawnerItems(Player player, ItemStack item, EntityType entityType, BigInteger amountPerItem, BigInteger remaining, boolean addAll) {
        if (!addAll) {
            // A regular merge consumes one physical item, even when it represents multiple spawners.
            ItemStack partialItem = remaining.signum() > 0 ? item.clone() : null;
            item.setAmount(item.getAmount() - 1);
            if (partialItem != null) {
                returnPartialSpawnerItem(player, partialItem, entityType, remaining);
            }
            return;
        }
        if (remaining.signum() <= 0) {
            item.setAmount(0);
            return;
        }
        if (remaining.compareTo(amountPerItem) < 0) {
            item.setAmount(1);
            updateSpawnerItemAmount(item, entityType, remaining);
            return;
        }

        BigInteger[] remainingItems = remaining.divideAndRemainder(amountPerItem);
        item.setAmount(remainingItems[0].intValue());
        if (remainingItems[1].signum() > 0) {
            returnPartialSpawnerItem(player, item.clone(), entityType, remainingItems[1]);
        }
    }

    private void returnPartialSpawnerItem(Player player, ItemStack item, EntityType entityType, BigInteger amount) {
        item.setAmount(1);
        updateSpawnerItemAmount(item, entityType, amount);
        for (ItemStack overflow : player.getInventory().addItem(item).values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), overflow);
        }
    }

    private void updateSpawnerItemAmount(ItemStack item, EntityType entityType, BigInteger amount) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        meta.getPersistentDataContainer().set(Keys.SPAWNER_AMOUNT, PersistentDataType.STRING, amount.toString());
        updateSpawnerItemName(meta, entityType, amount);
        item.setItemMeta(meta);
    }

    private void openSpawnerUpgradeGui(PlayerInteractEvent event, Block block, ItemStack item) {
        if (!spawnerConfig.isGuiEnabled() || !spawnerConfig.isUpgradesEnabled()
                || event.getHand() != EquipmentSlot.HAND || event.getPlayer().isSneaking()
                || (item != null && item.getType() != Material.AIR)) {
            return;
        }
        if (spawnerService.getStackedSpawner(block.getLocation()) instanceof StackedSpawnerImpl) {
            event.setCancelled(true);
            spawnerUpgradeGui.openGui(event.getPlayer(), block.getLocation());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!spawnerConfig.isEnabled()) {
            return;
        }

        Block block = event.getBlock();
        if (!SchedulerUtils.isOwnedByCurrentRegion(event.getPlayer(), block) || block.getType() != Material.SPAWNER) {
            return;
        }

        StackedSpawner stackedSpawner = spawnerService.getStackedSpawner(block.getLocation());
        if (stackedSpawner instanceof StackedSpawnerImpl impl) {
            handleStackedSpawnerBreak(event, block, impl);
            return;
        }

        handleNaturalSpawnerBreak(event, block);
    }

    private void handleStackedSpawnerBreak(BlockBreakEvent event, Block block, StackedSpawnerImpl impl) {
        BlockState state = block.getState();
        event.setCancelled(true);

        boolean canDrop = computeCanDropSpawnerItem(event.getPlayer());

        BigInteger removeAmount = BigInteger.ONE;
        if (event.getPlayer().isSneaking() && spawnerConfig.isSneakToReceiveStackedSpawner()) {
            removeAmount = impl.getAmount();
        }

        if (removeAmount.compareTo(impl.getAmount()) >= 0) {
            try {
                spawnerService.deleteStackedSpawner(impl);
            } catch (RuntimeException exception) {
                UltimateStacker.getInstance().getLogger().log(Level.SEVERE,
                        "Failed to remove stacked spawner at " + block.getLocation() + ".", exception);
                return;
            }
            block.setType(Material.AIR);
        } else {
            impl.removeAmount(removeAmount);
            try {
                stackedSpawnerManagerImpl.saveSpawner(impl);
            } catch (RuntimeException exception) {
                impl.addAmount(removeAmount);
                spawnerService.updateHologram(impl);
                UltimateStacker.getInstance().getLogger().log(Level.SEVERE,
                        "Failed to save stacked spawner amount at " + block.getLocation() + ".", exception);
                return;
            }
            spawnerService.updateHologram(impl);
        }

        if (canDrop && state instanceof CreatureSpawner spawner) {
            ItemStack drop = spawnerItemHandler.createSpawnerItem(spawner.getSpawnedType(), removeAmount);
            deliverSpawnerDrop(event.getPlayer(), block, drop);
        }
    }

    private void handleNaturalSpawnerBreak(BlockBreakEvent event, Block block) {
        if (!spawnerConfig.isNaturalSpawnersEnabled()) {
            return;
        }
        if (!(block.getState() instanceof CreatureSpawner spawner)) {
            return;
        }
        if (!spawner.getPersistentDataContainer().getKeys().isEmpty()) {
            return;
        }
        EntityType spawnedType = spawner.getSpawnedType();
        if (spawnedType == EntityType.UNKNOWN) {
            return;
        }

        Player player = event.getPlayer();

        if (spawnerConfig.isNaturalSpawnersRequirePermission() && !player.hasPermission("ultimatestacker.break.natural")) {
            if (spawnerConfig.getNaturalSpawnersWithoutPermission() == NaturalSpawnerNoPermissionBehavior.CANCEL_AND_MESSAGE) {
                event.setCancelled(true);
                Lang.send(player, "Spawners.Natural No Permission");
            }
            return;
        }

        event.setCancelled(true);
        boolean canDrop = computeCanDropSpawnerItem(player);
        block.setType(Material.AIR);

        if (canDrop) {
            ItemStack drop = spawnerItemHandler.createSpawnerItem(spawnedType, BigInteger.ONE);
            deliverSpawnerDrop(player, block, drop);
        }
    }

    private boolean computeCanDropSpawnerItem(Player player) {
        ItemStack handItem = player.getInventory().getItemInMainHand();
        Enchantment silkTouch = EnchantmentResolver.resolve("SILK_TOUCH");
        boolean hasSilkTouch = silkTouch != null && handItem.containsEnchantment(silkTouch);
        if (spawnerConfig.isSilkTouchRequired() && !hasSilkTouch) {
            return player.hasPermission("ultimatestacker.bypass.silktouch");
        }
        return true;
    }

    private void deliverSpawnerDrop(Player player, Block block, ItemStack drop) {
        if (spawnerConfig.isDropToInventory()) {
            player.getInventory().addItem(drop).forEach((idx, rem) ->
                    block.getWorld().dropItemNaturally(block.getLocation(), rem));
        } else {
            block.getWorld().dropItemNaturally(block.getLocation(), drop);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawnerExplosion(EntityExplodeEvent event) {
        SpawnerExplosionHandler.handleSpawnerExplosion(event, spawnerConfig, spawnerService, stackedSpawnerManagerImpl, spawnerItemHandler);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawnerSpawn(SpawnerSpawnEvent event) {
        if (!spawnerConfig.isEnabled()) {
            return;
        }

        CreatureSpawner spawner = event.getSpawner();
        if (!SchedulerUtils.isOwnedByCurrentRegion(spawner.getBlock())) {
            return;
        }

        StackedSpawner stackedSpawner = spawnerService.getStackedSpawner(spawner.getBlock().getLocation());
        if (stackedSpawner == null) {
            return;
        }

        spawnerService.applyUpgrades(stackedSpawner, spawner);

        event.setCancelled(true);

        BigInteger minSpawn = stackedSpawner.getAmount();
        int spawnCount = spawner.getSpawnCount();
        BigInteger spawnedAmount = getRandomSpawnAmount(minSpawn, spawnCount);
        Location spawnLocation = event.getLocation().clone();
        EntityType entityType = event.getEntityType();
        Runnable spawn = () -> {
            if (spawnLocation.getWorld() == null) {
                return;
            }
            var world = spawnLocation.getWorld();
            if (!spawnerConfig.isEnabled()
                    || !world.isChunkLoaded(spawnLocation.getBlockX() >> 4, spawnLocation.getBlockZ() >> 4)
                    || spawnLocation.getBlock().getType() != Material.SPAWNER
                    || spawnerService.getStackedSpawner(spawnLocation) != stackedSpawner
                    || !stackedSpawner.getAmount().equals(minSpawn)
                    || !(spawnLocation.getBlock().getState() instanceof CreatureSpawner currentSpawner)
                    || currentSpawner.getSpawnedType() != entityType
                    || currentSpawner.getSpawnCount() != spawnCount) {
                return;
            }

            StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.set(true);
            Entity spawned;

            try {
                spawned = world.spawnEntity(spawnLocation, entityType);
            } finally {
                StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.set(false);
            }

            if (!(spawned instanceof LivingEntity livingEntity)) {
                return;
            }

            livingEntity.getPersistentDataContainer().set(
                    Keys.INITIAL_STACK,
                    PersistentDataType.STRING,
                    spawnedAmount.toString()
            );

            livingEntity.getPersistentDataContainer().set(Keys.SPAWNER_MOB, PersistentDataType.BYTE, (byte) 1);
            SpawnerMobEffects.applyIfSpawnerMob(livingEntity, spawnerConfig);
            stackedEntityManager.handleEntitySpawn(livingEntity);
        };
        if (ServerProject.isFolia()) {
            SchedulerUtils.runLocationTask(UltimateStacker.getInstance(), spawnLocation, spawn);
        } else {
            spawn.run();
        }
    }

    private BigInteger getRandomSpawnAmount(BigInteger minSpawn, int spawnCount) {
        BigInteger maxSpawn = minSpawn.multiply(BigInteger.valueOf(Math.max(1, spawnCount)));
        if (maxSpawn.compareTo(minSpawn) <= 0) {
            return minSpawn;
        }
        if (maxSpawn.compareTo(BigInteger.valueOf(Long.MAX_VALUE)) < 0) {
            return BigInteger.valueOf(ThreadLocalRandom.current().nextLong(minSpawn.longValue(), maxSpawn.longValue() + 1));
        }

        BigInteger range = maxSpawn.subtract(minSpawn).add(BigInteger.ONE);
        BigInteger offset = new BigInteger(range.bitLength(), ThreadLocalRandom.current());
        while (offset.compareTo(range) >= 0) {
            offset = new BigInteger(range.bitLength(), ThreadLocalRandom.current());
        }
        return minSpawn.add(offset);
    }

    public void updateSpawnerItemName(ItemMeta meta, EntityType type, BigInteger amount) {
        spawnerItemHandler.updateSpawnerItemName(meta, type, amount);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerUseEgg(PlayerInteractEvent event) {
        SpawnerEggHandler.handlePlayerUseEgg(event, spawnerConfig, spawnerService, stackedSpawnerManagerImpl);
    }
}
