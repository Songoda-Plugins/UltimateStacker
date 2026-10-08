package net.vortexdevelopment.ultimatestacker.stack.spawner;

import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.ultimatestacker.config.SpawnerConfig;
import org.bukkit.block.CreatureSpawner;

@Component
public class SpawnerUpgradeService {

    @Inject
    private SpawnerConfig spawnerConfig;

    public double calculateUpgradeCost(String upgradeType, int currentLevel) {
        double baseCost = switch (upgradeType.toLowerCase()) {
            case "spawn-rate" -> 1000.0;
            case "max-entities" -> 1500.0;
            case "spawn-range" -> 2000.0;
            case "spawn-count" -> 2500.0;
            default -> 1000.0;
        };

        // Exponential cost scaling
        return baseCost * Math.pow(1.5, currentLevel);
    }

    public void applyUpgrades(StackedSpawnerImpl stackedSpawner, CreatureSpawner spawner) {
        // Upgrades are disabled for now
        /*
        if (!spawnerConfig.isUpgradesEnabled()) {
            return;
        }
        */

        // Apply max nearby entities
        if (stackedSpawner.getMaxNearbyEntities() != null) {
            spawner.setMaxNearbyEntities(stackedSpawner.getMaxNearbyEntities());
        }

        // Apply spawn range
        if (stackedSpawner.getSpawnRange() != null) {
            spawner.setSpawnRange(stackedSpawner.getSpawnRange());
        }

        // Apply custom entity type
        if (stackedSpawner.getCustomEntityType() != null && spawnerConfig.isCustomEntitySupport()) {
            // Try to set custom entity type (e.g., MythicMobs)
            // This would require integration with custom entity plugins
        }
    }

    public boolean purchaseUpgrade(org.bukkit.entity.Player player, StackedSpawnerImpl stackedSpawner, String upgradeType) {
        int currentLevel = getCurrentLevel(stackedSpawner, upgradeType);
        double cost = calculateUpgradeCost(upgradeType, currentLevel);

        // Check economy using SongodaCore's EconomyHook
        boolean success = false;
        try {
            Class<?> economyHookClass = Class.forName("com.songoda.core.hooks.plugin.vault.EconomyHook");
            java.util.concurrent.atomic.AtomicBoolean purchaseSucceeded = new java.util.concurrent.atomic.AtomicBoolean();
            java.lang.reflect.Method accessMethod = economyHookClass.getMethod("access", java.util.function.Consumer.class);
            accessMethod.invoke(null, (java.util.function.Consumer<Object>) economy -> {
                try {
                    java.lang.reflect.Method hasMethod = economy.getClass().getMethod("has", org.bukkit.entity.Player.class, double.class);
                    java.lang.reflect.Method withdrawMethod = economy.getClass().getMethod("withdraw", org.bukkit.entity.Player.class, double.class);
                    boolean has = (Boolean) hasMethod.invoke(economy, player, cost);
                    if (has) {
                        withdrawMethod.invoke(economy, player, cost);
                        purchaseSucceeded.set(true);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
            success = purchaseSucceeded.get();
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (!success) {
            return false;
        }

        // Apply upgrade
        applyUpgrade(stackedSpawner, upgradeType, currentLevel + 1);
        return true;
    }

    public int getCurrentLevel(StackedSpawnerImpl stackedSpawner, String upgradeType) {
        return switch (upgradeType.toLowerCase()) {
            case "spawn-rate" -> (int) ((stackedSpawner.getSpawnRateMultiplier() != null ? stackedSpawner.getSpawnRateMultiplier() : 1.0) - 1.0) * 10;
            case "max-entities" -> (stackedSpawner.getMaxNearbyEntities() != null ? stackedSpawner.getMaxNearbyEntities() : 6) - 6;
            case "spawn-range" -> (stackedSpawner.getSpawnRange() != null ? stackedSpawner.getSpawnRange() : 4) - 4;
            default -> 0;
        };
    }

    private void applyUpgrade(StackedSpawnerImpl stackedSpawner, String upgradeType, int level) {
        switch (upgradeType.toLowerCase()) {
            case "spawn-rate" -> {
                double multiplier = 1.0 + (level * 0.1);
                stackedSpawner.setSpawnRateMultiplier(multiplier);
            }
            case "max-entities" -> {
                int maxEntities = 6 + level;
                stackedSpawner.setMaxNearbyEntities(maxEntities);
            }
            case "spawn-range" -> {
                int range = 4 + level;
                stackedSpawner.setSpawnRange(range);
            }
        }
    }
}
