package com.songoda.ultimatestacker.stack.spawner.handler;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawnerManager;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerImpl;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerManagerImpl;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.math.BigInteger;
import java.util.logging.Level;

public final class SpawnerEggHandler {

    private SpawnerEggHandler() {
    }

    public static EntityType getSpawnEggEntityType(ItemStack item) {
        String typeName = item.getType().name();
        if (!typeName.endsWith("_SPAWN_EGG")) {
            return null;
        }

        typeName = typeName.substring(0, typeName.length() - "_SPAWN_EGG".length());
        if (typeName.equals("MOOSHROOM")) {
            return findEntityType("MUSHROOM_COW", "MOOSHROOM");
        }
        if (typeName.equals("ZOMBIE_PIGMAN")) {
            return findEntityType("PIG_ZOMBIE", "ZOMBIFIED_PIGLIN");
        }
        try {
            return EntityType.valueOf(typeName);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static EntityType findEntityType(String... names) {
        for (String name : names) {
            try {
                return EntityType.valueOf(name);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return null;
    }

    public static void handlePlayerUseEgg(PlayerInteractEvent event, SpawnerConfig spawnerConfig,
                                          StackedSpawnerManager spawnerService,
                                          StackedSpawnerManagerImpl stackedSpawnerManagerImpl) {
        if (!spawnerConfig.isEnabled() || event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null || !SchedulerUtils.isOwnedByCurrentRegion(event.getPlayer(), block) || block.getType() != Material.SPAWNER) {
            return;
        }
        ItemStack item = event.getItem();
        if (item == null || !item.getType().name().endsWith("_SPAWN_EGG")) {
            return;
        }

        event.setCancelled(true);
        if (!spawnerConfig.isEggsConvertSpawners()) {
            return;
        }

        if (spawnerConfig.isDisableMobEggUsage()) {
            Lang.send(event.getPlayer(), "Spawners.Egg Usage Disabled");
            return;
        }

        EntityType entityType = getSpawnEggEntityType(item);
        if (entityType == null || !event.getPlayer().hasPermission("ultimatestacker.egg." + entityType.name())) {
            return;
        }

        CreatureSpawner spawner = (CreatureSpawner) block.getState();
        EntityType previousType = spawner.getSpawnedType();
        StackedSpawnerImpl stackedSpawner = getOrTrackSpawner(block.getLocation(), spawnerService, stackedSpawnerManagerImpl);
        if (stackedSpawner == null) {
            return;
        }

        BigInteger spawnerAmount = stackedSpawner.getAmount();
        if (spawnerConfig.isRequireEggPerSpawner()
                && BigInteger.valueOf(item.getAmount()).compareTo(spawnerAmount) < 0) {
            Lang.send(event.getPlayer(), "Spawners.Insufficient Eggs",
                    new MiniMessagePlaceholder("amount", spawnerAmount.toString()));
            return;
        }

        if (entityType == previousType) {
            Lang.send(event.getPlayer(), "Spawners.Egg Same Type",
                    new MiniMessagePlaceholder("type", entityType.name()));
            return;
        }

        if (!convertSpawnerType(spawner, stackedSpawner, entityType, stackedSpawnerManagerImpl)) {
            return;
        }
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) {
            int eggsUsed = spawnerConfig.isRequireEggPerSpawner() ? spawnerAmount.intValue() : 1;
            item.setAmount(item.getAmount() - eggsUsed);
        }
        spawnerService.updateHologram(stackedSpawner);
    }

    private static StackedSpawnerImpl getOrTrackSpawner(Location location, StackedSpawnerManager spawnerService,
                                                        StackedSpawnerManagerImpl stackedSpawnerManagerImpl) {
        StackedSpawner stackedSpawner = spawnerService.getStackedSpawner(location);
        if (stackedSpawner != null) {
            return stackedSpawner instanceof StackedSpawnerImpl impl ? impl : null;
        }

        Block block = location.getBlock();
        if (!(block.getState() instanceof CreatureSpawner creatureSpawner)) {
            return null;
        }

        try {
            StackedSpawner created = spawnerService.createStackedSpawner(location, creatureSpawner.getSpawnedType(), BigInteger.ONE);
            return created instanceof StackedSpawnerImpl impl ? impl : null;
        } catch (RuntimeException exception) {
            UltimateStacker.getInstance().getLogger().log(Level.WARNING,
                    "Failed to track a spawner during spawn egg conversion at " + location + ".", exception);
            return null;
        }
    }

    private static boolean convertSpawnerType(CreatureSpawner spawner, StackedSpawnerImpl stackedSpawner,
                                              EntityType entityType, StackedSpawnerManagerImpl stackedSpawnerManagerImpl) {
        Location location = spawner.getLocation();
        EntityType previousType = spawner.getSpawnedType();
        String previousPersistentType = stackedSpawner.getPersistentEntityType();
        spawner.setSpawnedType(entityType);
        if (!spawner.update()) {
            return false;
        }
        stackedSpawner.setEntityType(entityType);
        stackedSpawner.setPersistentEntityType(entityType.name());
        try {
            stackedSpawnerManagerImpl.saveSpawner(stackedSpawner);
        } catch (RuntimeException exception) {
            CreatureSpawner rollback = (CreatureSpawner) location.getBlock().getState();
            rollback.setSpawnedType(previousType);
            rollback.update();
            stackedSpawner.setEntityType(previousType);
            stackedSpawner.setPersistentEntityType(previousPersistentType);
            UltimateStacker.getInstance().getLogger().log(Level.SEVERE,
                    "Failed to save a spawner egg conversion at " + location + ".", exception);
            return false;
        }
        return true;
    }
}
