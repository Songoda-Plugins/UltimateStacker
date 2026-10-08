package net.vortexdevelopment.ultimatestacker.api.modules.stack.spawner;

import org.bukkit.Location;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;

public interface StackedSpawnerManager {

    boolean isEnabled();
    StackedSpawner getStackedSpawner(Location location);
    StackedSpawner createStackedSpawner(BlockPlaceEvent event);
    void handleSpawnerBreak(BlockBreakEvent event);
    void applyUpgrades(StackedSpawner stackedSpawner, CreatureSpawner spawner);
    void updateHologram(StackedSpawner spawner);
    void removeHologram(StackedSpawner spawner);
    void deleteStackedSpawner(StackedSpawner spawner);
}
