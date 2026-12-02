package com.songoda.ultimatestacker.stack.spawner.upgrade;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.hooks.plugin.vault.EconomyHook;
import com.songoda.core.hooks.plugin.vault.EconomyWrapper;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.database.repository.SpawnerRepository;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerImpl;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerManagerImpl;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.logging.Level;

@Component
public class SpawnerUpgradeService {

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private SpawnerRepository spawnerRepository;

    public double calculateUpgradeCost(String upgradeType, int currentLevel) {
        if (currentLevel < 0) {
            throw new IllegalArgumentException("Upgrade level cannot be negative");
        }
        double baseCost = switch (normalizeUpgradeType(upgradeType)) {
            case "spawn-rate" -> spawnerConfig.getSpawnRateBaseCost();
            case "max-entities" -> spawnerConfig.getMaxEntitiesBaseCost();
            case "spawn-range" -> spawnerConfig.getSpawnRangeBaseCost();
            case "spawn-count" -> spawnerConfig.getSpawnCountBaseCost();
            default -> throw new IllegalArgumentException("Unsupported spawner upgrade: " + upgradeType);
        };
        double cost = baseCost * Math.pow(spawnerConfig.getUpgradeCostMultiplier(), currentLevel);
        if (!Double.isFinite(cost) || cost < 0.0) {
            throw new IllegalStateException("Spawner upgrade cost is invalid for " + upgradeType + " level " + currentLevel);
        }
        return cost;
    }

    public void applyUpgrades(StackedSpawnerImpl stackedSpawner, CreatureSpawner spawner) {
        if (!spawnerConfig.isUpgradesEnabled()) {
            return;
        }
        boolean changed = false;
        if (stackedSpawner.getBaseMinSpawnDelay() == null || stackedSpawner.getBaseMaxSpawnDelay() == null) {
            stackedSpawner.setBaseSpawnDelays(spawner.getMinSpawnDelay(), spawner.getMaxSpawnDelay());
            changed = true;
        }

        int minDelay = Math.max(1, (int) Math.ceil(stackedSpawner.getBaseMinSpawnDelay() / stackedSpawner.getSpawnRateMultiplier()));
        int maxDelay = Math.max(minDelay, (int) Math.ceil(stackedSpawner.getBaseMaxSpawnDelay() / stackedSpawner.getSpawnRateMultiplier()));
        if (spawner.getMinSpawnDelay() != minDelay) {
            spawner.setMinSpawnDelay(minDelay);
            changed = true;
        }
        if (spawner.getMaxSpawnDelay() != maxDelay) {
            spawner.setMaxSpawnDelay(maxDelay);
            changed = true;
        }
        if (spawner.getMaxNearbyEntities() != stackedSpawner.getMaxNearbyEntities()) {
            spawner.setMaxNearbyEntities(stackedSpawner.getMaxNearbyEntities());
            changed = true;
        }
        if (spawner.getSpawnRange() != stackedSpawner.getSpawnRange()) {
            spawner.setSpawnRange(stackedSpawner.getSpawnRange());
            changed = true;
        }
        if (spawner.getSpawnCount() != stackedSpawner.getSpawnCount()) {
            spawner.setSpawnCount(stackedSpawner.getSpawnCount());
            changed = true;
        }
        if (changed) {
            if (!spawner.update()) {
                throw new IllegalStateException("Could not update spawner block state at " + spawner.getBlock().getLocation());
            }
        }
    }

    public boolean purchaseUpgrade(Player player, StackedSpawnerImpl stackedSpawner, String upgradeType) {
        if (!spawnerConfig.isUpgradesEnabled() || player == null || stackedSpawner == null || !isSupportedUpgrade(upgradeType)) {
            return false;
        }
        Location location = stackedSpawner.getLocation();
        if (!SchedulerUtils.isOwnedByCurrentRegion(player) || !SchedulerUtils.isOwnedByCurrentRegion(location)) {
            return false;
        }
        int currentLevel = getCurrentLevel(stackedSpawner, upgradeType);
        if (currentLevel >= getMaximumLevel(upgradeType)) {
            return false;
        }
        double cost = calculateUpgradeCost(upgradeType, currentLevel);
        EconomyWrapper economy = EconomyHook.getEconomy().filter(EconomyWrapper::isEnabled).orElse(null);
        if (economy == null || !economy.has(player, cost)) {
            return false;
        }

        Block block = location.getBlock();
        if (block.getType() != Material.SPAWNER || !(block.getState() instanceof CreatureSpawner spawner)) {
            return false;
        }

        if (!transact(economy, "withdrawPlayer", player, cost)) {
            return false;
        }

        UpgradeSnapshot snapshot = new UpgradeSnapshot(stackedSpawner);
        try {
            applyUpgrade(stackedSpawner, upgradeType, currentLevel + 1);
            applyUpgrades(stackedSpawner, spawner);
            spawnerRepository.save(stackedSpawner.getData());
            return true;
        } catch (RuntimeException exception) {
            snapshot.restore(stackedSpawner);
            try {
                spawnerRepository.save(stackedSpawner.getData());
                applyUpgrades(stackedSpawner, spawner);
            } catch (RuntimeException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            if (!transact(economy, "depositPlayer", player, cost)) {
                exception.addSuppressed(new IllegalStateException("Economy provider could not refund a failed upgrade purchase."));
            }
            player.getServer().getLogger().log(Level.SEVERE,
                    "Failed to persist spawner upgrade " + upgradeType + " at " + location + "; the cost was refunded when supported.", exception);
            return false;
        }
    }

    public int getCurrentLevel(StackedSpawnerImpl stackedSpawner, String upgradeType) {
        return switch (normalizeUpgradeType(upgradeType)) {
            case "spawn-rate" -> (int) Math.round((stackedSpawner.getSpawnRateMultiplier() - 1.0) * 10.0);
            case "max-entities" -> stackedSpawner.getMaxNearbyEntities() - 6;
            case "spawn-range" -> stackedSpawner.getSpawnRange() - 4;
            case "spawn-count" -> stackedSpawner.getSpawnCount() - 4;
            default -> throw new IllegalArgumentException("Unsupported spawner upgrade: " + upgradeType);
        };
    }

    public int getMaximumLevel(String upgradeType) {
        return switch (normalizeUpgradeType(upgradeType)) {
            case "spawn-rate" -> spawnerConfig.getSpawnRateMaxLevel();
            case "max-entities" -> spawnerConfig.getMaxEntitiesMaxLevel();
            case "spawn-range" -> spawnerConfig.getSpawnRangeMaxLevel();
            case "spawn-count" -> spawnerConfig.getSpawnCountMaxLevel();
            default -> throw new IllegalArgumentException("Unsupported spawner upgrade: " + upgradeType);
        };
    }

    public boolean isEconomyAvailable() {
        return EconomyHook.getEconomy().filter(EconomyWrapper::isEnabled).isPresent();
    }

    private boolean isSupportedUpgrade(String upgradeType) {
        if (upgradeType == null) {
            return false;
        }
        return switch (upgradeType.toLowerCase(Locale.ROOT)) {
            case "spawn-rate", "max-entities", "spawn-range", "spawn-count" -> true;
            default -> false;
        };
    }

    private String normalizeUpgradeType(String upgradeType) {
        if (upgradeType == null) {
            throw new IllegalArgumentException("Upgrade type cannot be null");
        }
        return upgradeType.toLowerCase(Locale.ROOT);
    }

    private void applyUpgrade(StackedSpawnerImpl stackedSpawner, String upgradeType, int level) {
        switch (normalizeUpgradeType(upgradeType)) {
            case "spawn-rate" -> stackedSpawner.setSpawnRateMultiplier(1.0 + level * 0.1);
            case "max-entities" -> stackedSpawner.setMaxNearbyEntities(6 + level);
            case "spawn-range" -> stackedSpawner.setSpawnRange(4 + level);
            case "spawn-count" -> stackedSpawner.setSpawnCount(4 + level);
            default -> throw new IllegalArgumentException("Unsupported spawner upgrade: " + upgradeType);
        }
    }

    private boolean transact(EconomyWrapper economy, String methodName, Player player, double amount) {
        try {
            Method transactionMethod = economy.getClass().getMethod(methodName, org.bukkit.OfflinePlayer.class, double.class);
            Object response = transactionMethod.invoke(economy, player, amount);
            if (response == null) {
                return false;
            }
            Object success = response.getClass().getMethod("transactionSuccess").invoke(response);
            return success instanceof Boolean result && result;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            UltimateStacker.getInstance().getLogger().log(Level.WARNING,
                    "Economy provider failed to " + methodName + " for spawner upgrade.", exception);
            return false;
        }
    }

    private static final class UpgradeSnapshot {
        private final double spawnRate;
        private final int maxNearbyEntities;
        private final int spawnRange;
        private final int spawnCount;
        private final Integer baseMinDelay;
        private final Integer baseMaxDelay;

        private UpgradeSnapshot(StackedSpawnerImpl spawner) {
            spawnRate = spawner.getSpawnRateMultiplier();
            maxNearbyEntities = spawner.getMaxNearbyEntities();
            spawnRange = spawner.getSpawnRange();
            spawnCount = spawner.getSpawnCount();
            baseMinDelay = spawner.getBaseMinSpawnDelay();
            baseMaxDelay = spawner.getBaseMaxSpawnDelay();
        }

        private void restore(StackedSpawnerImpl spawner) {
            spawner.setSpawnRateMultiplier(spawnRate);
            spawner.setMaxNearbyEntities(maxNearbyEntities);
            spawner.setSpawnRange(spawnRange);
            spawner.setSpawnCount(spawnCount);
            if (baseMinDelay != null && baseMaxDelay != null) {
                spawner.setBaseSpawnDelays(baseMinDelay, baseMaxDelay);
            }
        }
    }
}
