package com.songoda.ultimatestacker.stack.spawner;

import com.songoda.core.SongodaPlugin;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.api.common.CleanupAction;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.event.spawner.SpawnerPlaceEvent;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawnerManager;
import com.songoda.ultimatestacker.config.MobsConfig;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.config.SpawnerTypesConfig;
import com.songoda.ultimatestacker.database.entity.SpawnerStackData;
import com.songoda.ultimatestacker.database.repository.SpawnerRepository;
import com.songoda.ultimatestacker.stack.ValidatedStackLocation;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerHologramHandler;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerItemHandler;
import com.songoda.ultimatestacker.stack.spawner.upgrade.SpawnerUpgradeService;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

@Component
public class StackedSpawnerManagerImpl implements StackedSpawnerManager, Listener {

    private final Map<Location, StackedSpawnerImpl> spawnerCache = new ConcurrentHashMap<>();

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private SpawnerTypesConfig spawnerTypesConfig;

    @Inject
    private SpawnerRepository spawnerRepository;

    @Inject
    private MobsConfig mobsConfig;

    @Inject
    private SpawnerUpgradeService upgradeService;

    public void loadLoadedWorlds() {
        for (World world : Bukkit.getWorlds()) {
            loadWorld(world);
        }
    }

    public void loadWorld(World world) {
        CleanupAction action = spawnerConfig.getCleanupAction();
        for (SpawnerStackData data : spawnerRepository.loadByWorldName(world.getName())) {
            Location location;
            try {
                location = new ValidatedStackLocation(data.getLocation()).toLocation();
            } catch (IllegalArgumentException exception) {
                handleInvalidRecord(data, action, exception.getMessage());
                continue;
            }

            StackedSpawnerImpl spawner = new StackedSpawnerImpl(data);
            Location key = normalizeLocation(location);
            spawnerCache.put(key, spawner);
            SchedulerUtils.runLocationTask(SongodaPlugin.getInstance(), location, () -> {
                if (spawnerCache.get(key) != spawner) {
                    return;
                }
                if (spawner.getEntityType() == null
                        && location.getBlock().getState() instanceof CreatureSpawner creatureSpawner) {
                    EntityType entityType = creatureSpawner.getSpawnedType();
                    if (entityType != null) {
                        spawner.setEntityType(entityType);
                        spawner.setPersistentEntityType(entityType.name());
                        saveSpawner(spawner);
                    }
                }
                SpawnerHologramHandler.removeHologram(spawner);
                updateHologram(spawner);
            });
        }
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        loadWorld(event.getWorld());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldUnload(WorldUnloadEvent event) {
        if (!event.isCancelled()) {
            unloadWorld(event.getWorld());
        }
    }

    @Override
    public boolean isEnabled() {
        return spawnerConfig.isEnabled();
    }

    @Override
    public StackedSpawner getStackedSpawner(Location location) {
        if (location == null) {
            return null;
        }
        SchedulerUtils.requireOwnedByCurrentRegion(location, "Spawner operations");
        return spawnerCache.get(normalizeLocation(location));
    }

    public StackedSpawner createStackedSpawnerFromPlacementEvent(@NotNull BlockPlaceEvent event) {
        if (!spawnerConfig.isEnabled()) {
            return null;
        }
        SchedulerUtils.requireOwnedByCurrentRegion(event.getBlock(), "Spawner operations");

        Block block = event.getBlock();
        if (block.getType() != Material.SPAWNER) {
            return null;
        }

        Location location = block.getLocation();
        StackedSpawnerImpl stackedSpawner = new StackedSpawnerImpl(location);
        stackedSpawner.setAmount(SpawnerItemHandler.getSpawnerItemAmount(event.getItemInHand()));

        EntityType entityType = getSpawnerEntityType(event);
        if (entityType == null) {
            return null;
        }

        if (block.getState() instanceof CreatureSpawner creatureSpawner && creatureSpawner.getSpawnedType() != entityType) {
            creatureSpawner.setSpawnedType(entityType);
            creatureSpawner.update(false, false);
        }
        stackedSpawner.setEntityType(entityType);
        stackedSpawner.setPersistentEntityType(entityType.name());

        Location key = normalizeLocation(location);
        spawnerCache.put(key, stackedSpawner);
        spawnerRepository.saveAsync(stackedSpawner.getData());

        SpawnerPlaceEvent placeEvent = new SpawnerPlaceEvent(event, stackedSpawner);
        Bukkit.getPluginManager().callEvent(placeEvent);
        if (placeEvent.isCancelled()) {
            event.setCancelled(true);
            deleteStackedSpawner(stackedSpawner);
            return null;
        }

        updateHologram(stackedSpawner);
        return stackedSpawner;
    }

    @Override
    public void deleteStackedSpawner(@NotNull StackedSpawner spawnerInterface) {
        if (!(spawnerInterface instanceof StackedSpawnerImpl spawner)) {
            return;
        }
        SchedulerUtils.requireOwnedByCurrentRegion(spawner.getLocation(), "Spawner operations");
        removeHologram(spawner);
        spawnerCache.remove(normalizeLocation(spawner.getLocation()));
        CompletableFuture.runAsync(() -> {
            try {
                spawnerRepository.delete(spawner.getData());
            } catch (RuntimeException exception) {
                Bukkit.getLogger().log(Level.SEVERE,
                        "Failed to delete stacked spawner from database at " + spawner.getLocation(), exception);
            }
        });
    }

    @Override
    public void applyUpgrades(@NotNull StackedSpawner stackedSpawner, @NotNull CreatureSpawner spawner) {
        if (!spawnerConfig.isUpgradesEnabled() || !(stackedSpawner instanceof StackedSpawnerImpl impl)) {
            return;
        }
        boolean needsBaseDelay = impl.getBaseMinSpawnDelay() == null || impl.getBaseMaxSpawnDelay() == null;
        upgradeService.applyUpgrades(impl, spawner);
        if (needsBaseDelay) {
            saveSpawner(impl);
        }
    }

    @Override
    public void updateHologram(@NotNull StackedSpawner spawnerInterface) {
        if (!(spawnerInterface instanceof StackedSpawnerImpl spawner)) {
            return;
        }
        SchedulerUtils.requireOwnedByCurrentRegion(spawner.getLocation(), "Spawner operations");
        if (spawnerCache.get(normalizeLocation(spawner.getLocation())) != spawner) {
            return;
        }
        SpawnerHologramHandler.updateHologram(spawner, spawnerConfig, spawnerTypesConfig, mobsConfig);
    }

    @Override
    public void removeHologram(@NotNull StackedSpawner spawnerInterface) {
        if (!(spawnerInterface instanceof StackedSpawnerImpl spawner)) {
            return;
        }
        SchedulerUtils.requireOwnedByCurrentRegion(spawner.getLocation(), "Spawner operations");
        SpawnerHologramHandler.removeHologram(spawner);
    }

    public void unloadWorld(World world) {
        spawnerCache.keySet().removeIf(loc -> loc.getWorld() != null && loc.getWorld().equals(world));
    }

    private void handleInvalidRecord(SpawnerStackData data, CleanupAction action, String reason) {
        String description = "stacked_spawners record ID " + data.getId() + ": " + reason;
        if (action == CleanupAction.WARN) {
            SongodaPlugin.getInstance().getLogger().warning("Skipping invalid " + description + ". Database record retained.");
        } else if (action == CleanupAction.REMOVE) {
            try {
                spawnerRepository.delete(data);
                SongodaPlugin.getInstance().getLogger().info("Removed invalid " + description + ".");
            } catch (RuntimeException exception) {
                SongodaPlugin.getInstance().getLogger().log(Level.SEVERE,
                        "Failed to remove invalid " + description
                                + ". Record skipped and retained in the database.", exception);
            }
        }
    }

    public void saveSpawner(StackedSpawnerImpl spawner) {
        spawnerRepository.saveAsync(spawner.getData());
    }

    @Override
    public StackedSpawner createStackedSpawner(@NotNull Location location, @NotNull EntityType entityType, @NotNull BigInteger amount) {
        if (!spawnerConfig.isEnabled()) {
            return null;
        }
        SchedulerUtils.requireOwnedByCurrentRegion(location, "Spawner operations");
        if (amount == null || amount.signum() <= 0) {
            return null;
        }

        Location key = normalizeLocation(location);
        if (spawnerCache.containsKey(key)) {
            return null;
        }

        StackedSpawnerImpl spawner = new StackedSpawnerImpl(key);
        spawner.setAmount(amount);
        spawner.setEntityType(entityType);
        spawner.setPersistentEntityType(entityType.name());
        spawnerRepository.saveAsync(spawner.getData());
        spawnerCache.put(key, spawner);
        try {
            updateHologram(spawner);
        } catch (RuntimeException exception) {
            SongodaPlugin.getInstance().getLogger().log(Level.WARNING,
                    "[UltimateStacker] Created stacked spawner at " + location
                            + ", but failed to update its hologram.", exception);
        }
        return spawner;
    }

    private EntityType getSpawnerEntityType(BlockPlaceEvent event) {
        if (!event.getItemInHand().hasItemMeta()) {
            return null;
        }
        String typeName = event.getItemInHand().getItemMeta().getPersistentDataContainer().get(Keys.SPAWNER_TYPE, PersistentDataType.STRING);
        if (typeName == null) {
            return null;
        }
        try {
            return EntityType.valueOf(typeName);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public void deleteStackedSpawnerWithRetry(StackedSpawner spawnerInterface) {
        deleteStackedSpawner(spawnerInterface);
    }

    private Location normalizeLocation(Location location) {
        return new Location(location.getWorld(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }
}
