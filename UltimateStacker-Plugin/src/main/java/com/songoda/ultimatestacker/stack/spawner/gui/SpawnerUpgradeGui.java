package com.songoda.ultimatestacker.stack.spawner.gui;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.gui.Gui;
import com.songoda.core.gui.ItemStackBuilder;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.config.SpawnerUpgradeGuiConfig;
import com.songoda.ultimatestacker.config.SpawnerUpgradeGuiConfig.Item;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerImpl;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerManagerImpl;
import com.songoda.ultimatestacker.stack.spawner.upgrade.SpawnerUpgradeService;
import net.kyori.adventure.text.Component;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

@net.vortexdevelopment.vinject.annotation.component.Component
public class SpawnerUpgradeGui {

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private SpawnerUpgradeGuiConfig guiConfig;

    @Inject
    private StackedSpawnerManagerImpl spawnerManager;

    @Inject
    private SpawnerUpgradeService upgradeService;

    public void openGui(Player player, Location location) {
        if (!SchedulerUtils.isOwnedByCurrentRegion(player)) {
            SchedulerUtils.runEntityTask(UltimateStacker.getInstance(), player, () -> openGui(player, location));
            return;
        }
        if (!SchedulerUtils.isOwnedByCurrentRegion(location)) {
            Lang.send(player, "Spawners.Upgrade Different Region");
            return;
        }
        if (!spawnerConfig.isGuiEnabled() || !spawnerConfig.isUpgradesEnabled()) {
            return;
        }
        if (!(spawnerManager.getStackedSpawner(location) instanceof StackedSpawnerImpl stackedSpawner)) {
            Lang.send(player, "Spawners.Upgrade Unavailable");
            return;
        }

        Gui gui = new Gui(AdventureUtils.formatComponent(guiConfig.getTitle()),
                Math.max(1, Math.min(6, guiConfig.getRows())));
        Material border = resolveMaterial(guiConfig.getFiller().getMaterial(), Material.BLACK_STAINED_GLASS_PANE);
        ItemStack filler = new ItemStackBuilder().setType(border).setDisplayName(guiConfig.getFiller().getName()).build();
        gui.fillBorder(filler);

        ItemStack stackItem = new ItemStackBuilder()
                .setType(resolveMaterial(guiConfig.getItems().getStackDisplay().getMaterial(), Material.SPAWNER))
                .setDisplayName(guiConfig.getItems().getStackDisplay().getName(),
                        new MiniMessagePlaceholder("amount", stackedSpawner.getAmount().toString()))
                .build();
        gui.addItem(stackItem, (event, holder, item) -> event.setCancelled(true),
                guiConfig.getItems().getStackDisplay().getX(), guiConfig.getItems().getStackDisplay().getY());

        addUpgrade(gui, player, stackedSpawner, "spawn-rate", guiConfig.getItems().getSpawnRate());
        addUpgrade(gui, player, stackedSpawner, "max-entities", guiConfig.getItems().getMaxEntities());
        addUpgrade(gui, player, stackedSpawner, "spawn-range", guiConfig.getItems().getSpawnRange());
        addUpgrade(gui, player, stackedSpawner, "spawn-count", guiConfig.getItems().getSpawnCount());

        Item closeSettings = guiConfig.getItems().getClose();
        ItemStack closeButton = new ItemStackBuilder()
                .setType(resolveMaterial(closeSettings.getMaterial(), Material.BARRIER))
                .setDisplayName(closeSettings.getName())
                .build();
        gui.addItem(closeButton, (event, holder, item) -> {
            event.setCancelled(true);
            player.closeInventory();
        }, closeSettings.getX(), closeSettings.getY());
        gui.open(player);
    }

    private void addUpgrade(Gui gui, Player player, StackedSpawnerImpl stackedSpawner,
                            String upgradeType, Item itemSettings) {
        int currentLevel = upgradeService.getCurrentLevel(stackedSpawner, upgradeType);
        int maxLevel = upgradeService.getMaximumLevel(upgradeType);
        double cost = upgradeService.calculateUpgradeCost(upgradeType, currentLevel);
        boolean conditionMet = "MAX_LEVEL".equalsIgnoreCase(itemSettings.getCondition()) && currentLevel >= maxLevel;
        String materialName = conditionMet && !itemSettings.getOffMaterial().isBlank()
                ? itemSettings.getOffMaterial() : itemSettings.getMaterial();
        List<MiniMessagePlaceholder> placeholders = List.of(
                new MiniMessagePlaceholder("level", String.valueOf(currentLevel)),
                new MiniMessagePlaceholder("max", String.valueOf(maxLevel)),
                new MiniMessagePlaceholder("cost", String.format("%.2f", cost)));
        ItemStack item = new ItemStackBuilder()
                .setType(resolveMaterial(materialName, Material.BARRIER))
                .setDisplayName(itemSettings.getName(), placeholders.toArray(MiniMessagePlaceholder[]::new))
                .build();
        List<Component> lore = new ArrayList<>();
        for (String line : itemSettings.getLore()) {
            lore.add(line.isEmpty() ? Component.empty()
                    : AdventureUtils.formatComponent(line, placeholders.toArray(MiniMessagePlaceholder[]::new)));
        }
        AdventureUtils.appendItemLore(item, lore);
        String action = itemSettings.getAction().toLowerCase(java.util.Locale.ROOT);
        String purchaseType = action.startsWith("upgrade:") ? action.substring("upgrade:".length()) : upgradeType;
        gui.addItem(item, (event, holder, guiItem) -> {
            event.setCancelled(true);
            if (currentLevel >= upgradeService.getMaximumLevel(upgradeType)) {
                Lang.send(player, "Spawners.Upgrade Maxed");
                return;
            }
            if (!SchedulerUtils.isOwnedByCurrentRegion(player)
                    || !SchedulerUtils.isOwnedByCurrentRegion(stackedSpawner.getLocation())) {
                Lang.send(player, "Spawners.Upgrade Different Region");
                return;
            }
            if (!upgradeService.isEconomyAvailable()) {
                Lang.send(player, "Spawners.Upgrade Economy Unavailable");
                return;
            }
            if (upgradeService.purchaseUpgrade(player, stackedSpawner, purchaseType)) {
                Lang.send(player, "Spawners.Upgrade Purchased");
                openGui(player, stackedSpawner.getLocation());
            } else {
                Lang.send(player, "Spawners.Insufficient Funds",
                        new MiniMessagePlaceholder("cost", String.format("%.2f", cost)));
            }
        }, itemSettings.getX(), itemSettings.getY());
    }

    private Material resolveMaterial(String materialName, Material fallback) {
        if (materialName == null) {
            return fallback;
        }
        Material material = Material.matchMaterial(materialName);
        return material == null ? fallback : material;
    }
}
