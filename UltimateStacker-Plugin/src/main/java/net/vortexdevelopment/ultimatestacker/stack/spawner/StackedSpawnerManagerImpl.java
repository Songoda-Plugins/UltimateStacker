package net.vortexdevelopment.ultimatestacker.stack.spawner;

import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.annotation.lifecycle.PostConstruct;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.core.text.hologram.Hologram;
import com.songoda.core.text.hologram.HologramManager;
import net.vortexdevelopment.ultimatestacker.api.event.spawner.SpawnerBreakEvent;
import net.vortexdevelopment.ultimatestacker.api.event.spawner.SpawnerPlaceEvent;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.spawner.StackedSpawnerManager;
import net.vortexdevelopment.ultimatestacker.config.SpawnerConfig;
import net.vortexdevelopment.ultimatestacker.repository.SpawnerRepository;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class StackedSpawnerManagerImpl implements StackedSpawnerManager {

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private SpawnerRepository spawnerRepository;

    @Inject
    private net.vortexdevelopment.ultimatestacker.config.MobsConfig mobsConfig;

    private final Map<Location, StackedSpawnerImpl> spawnerCache = new ConcurrentHashMap<>();

    @PostConstruct
    private void init() {
        loadCache();
    }

    public void loadCache() {
        spawnerCache.clear();
        net.vortexdevelopment.ultimatestacker.api.common.CleanupAction action = spawnerConfig.getCleanupAction();

        for (StackedSpawnerImpl spawner : spawnerRepository.findAll()) {
            if (spawner.getLocation() != null) {
                Block block = spawner.getLocation().getBlock();
                boolean isValid = block.getType() == Material.SPAWNER;

                if (!isValid) {
                    handleInvalidSpawner(spawner, action);
                    continue;
                }

                if (block.getState() instanceof CreatureSpawner cs) {
                    spawner.setEntityType(cs.getSpawnedType());
                    // Sync persistent type if not set or changed
                    String currentType = cs.getSpawnedType().name();
                    if (spawner.getPersistentEntityType() == null || !spawner.getPersistentEntityType().equals(currentType)) {
                        spawner.setPersistentEntityType(currentType);
                        spawnerRepository.save(spawner);
                    }
                }

                spawnerCache.put(spawner.getLocation(), spawner);
                updateHologram(spawner);
            }
        }
    }

    private void handleInvalidSpawner(StackedSpawnerImpl spawner, net.vortexdevelopment.ultimatestacker.api.common.CleanupAction action) {
        String locStr = spawner.getLocation().getWorld().getName() + ", " + spawner.getLocation().getBlockX() + ", " + spawner.getLocation().getBlockY() + ", " + spawner.getLocation().getBlockZ();
        String typeInfo = spawner.getPersistentEntityType() != null ? spawner.getPersistentEntityType() : "Unknown";

        switch (action) {
            case WARN:
                org.bukkit.Bukkit.getLogger().warning("[UltimateStacker] Invalid spawner found at " + locStr + " (Type: " + typeInfo + ", Amount: " + spawner.getAmount() + "). Skipping...");
                break;
            case REMOVE:
                org.bukkit.Bukkit.getLogger().info("[UltimateStacker] Removing invalid spawner from database: " + locStr + " (Type: " + typeInfo + ", Amount: " + spawner.getAmount() + ")");
                spawnerRepository.delete(spawner);
                break;
            case SKIP:
            default:
                // Do nothing, just don't add to cache
                break;
        }
    }

    @Override
    public boolean isEnabled() {
        return spawnerConfig.isEnabled();
    }

    @Override
    public StackedSpawner getStackedSpawner(Location location) {
        if (location == null) return null;
        return spawnerCache.get(location);
    }

    @Override
    public StackedSpawner createStackedSpawner(BlockPlaceEvent event) {
        if (!spawnerConfig.isEnabled()) {
            return null;
        }

        Block block = event.getBlock();
        if (block.getType() != Material.SPAWNER) {
            return null;
        }

        Location location = block.getLocation();
        StackedSpawnerImpl stackedSpawner = new StackedSpawnerImpl();
        stackedSpawner.setLocation(location);
        stackedSpawner.setAmount(BigInteger.ONE);

        // Get entity type from spawner
        if (block.getState() instanceof CreatureSpawner cs) {
            stackedSpawner.setEntityType(cs.getSpawnedType());
            stackedSpawner.setPersistentEntityType(cs.getSpawnedType().name());
        }

        stackedSpawner = spawnerRepository.save(stackedSpawner);
        spawnerCache.put(location, stackedSpawner);

        // Emit event
        SpawnerPlaceEvent placeEvent = new SpawnerPlaceEvent(event, stackedSpawner);
        org.bukkit.Bukkit.getPluginManager().callEvent(placeEvent);

        updateHologram(stackedSpawner);

        return stackedSpawner;
    }

    @Override
    public void handleSpawnerBreak(BlockBreakEvent event) {
        if (!spawnerConfig.isEnabled()) {
            return;
        }

        Block block = event.getBlock();
        if (block.getType() != Material.SPAWNER) {
            return;
        }

        Location location = block.getLocation();
        StackedSpawner stackedSpawner = getStackedSpawner(location);

        if (stackedSpawner == null) {
            return; // Not a stacked spawner
        }

        // Emit event
        SpawnerBreakEvent breakEvent = new SpawnerBreakEvent(event, (StackedSpawnerImpl) stackedSpawner);
        org.bukkit.Bukkit.getPluginManager().callEvent(breakEvent);

        if (breakEvent.isCancelled()) {
            event.setCancelled(true);
            return;
        }

        // Remove one from stack
        StackedSpawnerImpl stackedSpawnerImpl = (StackedSpawnerImpl) stackedSpawner;
        if (stackedSpawnerImpl.getAmount().compareTo(BigInteger.ONE) > 0) {
            stackedSpawnerImpl.removeAmount(BigInteger.ONE);
            spawnerRepository.save(stackedSpawnerImpl);
            event.setCancelled(true);
            updateHologram(stackedSpawnerImpl);
            // Don't break the block, just reduce stack
        } else {
            // Last spawner, remove from everything
            deleteStackedSpawner(stackedSpawnerImpl);
        }
    }

    @Override
    public void deleteStackedSpawner(StackedSpawner spawnerInterface) {
        if (!(spawnerInterface instanceof StackedSpawnerImpl spawner)) {
            return;
        }

        // Must remove hologram BEFORE deleting from repository to preserve ID
        removeHologram(spawner);
        spawnerRepository.delete(spawner);
        if (spawner.getLocation() != null) {
            spawnerCache.remove(spawner.getLocation());
        }
    }

    @Override
    public void applyUpgrades(StackedSpawner stackedSpawner, CreatureSpawner spawner) {
        /* Currently Unsupported
        if (!spawnerConfig.isUpgradesEnabled()) {
            return;
        }

        upgradeService.applyUpgrades((StackedSpawnerImpl) stackedSpawner, spawner);
        */
    }

    @Override
    public void updateHologram(StackedSpawner spawnerInterface) {
        if (!spawnerConfig.isHologramsEnabled()) return;
        if (!(spawnerInterface instanceof StackedSpawnerImpl spawner)) return;
        if (spawner.getLocation() == null) return;
        if (!spawner.getLocation().getChunk().isLoaded()) return;

        String id = "spawner_" + spawner.getId();
        Hologram hologram = HologramManager.getHologram(id);
        
        if (hologram == null) {
            org.bukkit.Location loc = spawner.getLocation().clone().add(0.5, 1.2, 0.5);
            hologram = new Hologram(id, loc);

            // Register placeholders
            hologram.registerPlaceholder(() -> new MiniMessagePlaceholder("amount", spawner.getAmount().toString()), 20L);
            hologram.registerPlaceholder(() -> {
                org.bukkit.entity.EntityType entityType = spawner.getEntityType();

                Object typeValue = "Unknown";
                if (entityType != null) {
                    typeValue = mobsConfig.getDisplayNameComponent(entityType, spawnerConfig.isAutoTranslateNames());
                } else if (spawner.getCustomEntityType() != null) {
                    typeValue = spawner.getCustomEntityType();
                }

                return typeValue instanceof net.kyori.adventure.text.Component comp ?
                        new MiniMessagePlaceholder("type", comp) :
                        new MiniMessagePlaceholder("type", (String) typeValue);
            }, 0L);

            HologramManager.createHologram(hologram);
        }
        
        hologram.setLines(Lang.replaceStaticPlaceholders(new ArrayList<>(spawnerConfig.getHologramFormat())));
    }

    @Override
    public void removeHologram(StackedSpawner spawnerInterface) {
        if (!(spawnerInterface instanceof StackedSpawnerImpl spawner)) return;
        String id = "spawner_" + spawner.getId();
        com.songoda.core.text.hologram.Hologram hologram = com.songoda.core.text.hologram.HologramManager.getHologram(id);
        if (hologram != null) {
            com.songoda.core.text.hologram.HologramManager.removeHologram(hologram);
        }
    }
}
