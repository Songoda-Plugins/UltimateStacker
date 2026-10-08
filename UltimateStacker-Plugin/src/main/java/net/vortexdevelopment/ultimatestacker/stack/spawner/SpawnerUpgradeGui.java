package net.vortexdevelopment.ultimatestacker.stack.spawner;

import net.kyori.adventure.text.Component;
import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.core.gui.Gui;
import com.songoda.core.gui.ItemStackBuilder;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.spawner.StackedSpawnerManager;
import net.vortexdevelopment.ultimatestacker.config.SpawnerConfig;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/* 
@net.vortexdevelopment.vinject.annotation.component.Component
public class SpawnerUpgradeGui {

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private StackedSpawnerManager spawnerService;

    @Inject
    private SpawnerUpgradeService upgradeService;

    public void openGui(Player player, Location spawnerLocation) {
        if (!spawnerConfig.isEnabled()) {
            Lang.send(player, "General.No Permission");
            return;
        }

        StackedSpawner stackedSpawner = spawnerService.getStackedSpawner(spawnerLocation);
        if (stackedSpawner == null) {
            Lang.send(player, "General.Error");
            return;
        }
        StackedSpawnerImpl stackedSpawnerImpl = (StackedSpawnerImpl) stackedSpawner;

        String title = Lang.getString("GUI.Spawner.Title");
        Gui gui = new Gui(title, 4);

        // Add border
        gui.fillBorder(new ItemStack(Material.BLACK_STAINED_GLASS_PANE));

        // Stack amount display
        String stackName = Lang.getString("GUI.Spawner.Stack Amount");
        ItemStack stackItem = new ItemStackBuilder()
                .setType(Material.SPAWNER)
                .setDisplayName(stackName, new MiniMessagePlaceholder("amount", stackedSpawnerImpl.getAmount().toString()))
                .build();
        gui.addItem(stackItem,  (event, gui1, guiItem) -> {
            event.setCancelled(true);
        }, 4, 1);

        // Upgrade buttons
        addUpgradeButton(gui, player, stackedSpawnerImpl, "spawn-rate", Material.CLOCK, 2, 1);
        addUpgradeButton(gui, player, stackedSpawnerImpl, "max-entities", Material.ZOMBIE_HEAD, 4, 1);
        addUpgradeButton(gui, player, stackedSpawnerImpl, "spawn-range", Material.COMPASS, 6, 1);
        addUpgradeButton(gui, player, stackedSpawnerImpl, "spawn-count", Material.EGG, 4, 2);
        
        // Close button
        String closeName = Lang.getString("GUI.Close Button Name");
        ItemStack closeButton = new ItemStackBuilder()
                .setType(Material.BARRIER)
                .setDisplayName(closeName)
                .build();
        gui.addItem(closeButton, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            player.closeInventory();
        }, 4, 3);

        gui.open(player);
    }

    private void addUpgradeButton(Gui gui, Player player, StackedSpawnerImpl stackedSpawner, 
                                  String upgradeType, Material material, int x, int y) {
        int currentLevel = upgradeService.getCurrentLevel(stackedSpawner, upgradeType);
        double cost = upgradeService.calculateUpgradeCost(upgradeType, currentLevel);

        String nameFormat = Lang.getString("GUI.Spawner.Upgrade " + capitalize(upgradeType));
        List<Component> lore = new ArrayList<>();
        lore.add(AdventureUtils.formatComponent(
                "<primary-color>Current Level: <secondary-color><level>",
                new MiniMessagePlaceholder("level", String.valueOf(currentLevel))
        ));
        lore.add(AdventureUtils.formatComponent(
                "<primary-color>Cost: <secondary-color><cost>",
                new MiniMessagePlaceholder("cost", String.format("%.2f", cost))
        ));
        lore.add(Component.empty());
        lore.add(AdventureUtils.formatComponent("<primary-color>Click to upgrade"));

        ItemStack item = new ItemStackBuilder()
                .setType(material)
                .setDisplayName(nameFormat)
                .build();
        
        AdventureUtils.formatItemLore(item, lore);

        gui.addItem(item, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            boolean success = upgradeService.purchaseUpgrade(player, stackedSpawner, upgradeType);
            if (success) {
                Lang.send(player, "Spawners.Upgrade Purchased");
                // Refresh GUI
                openGui(player, stackedSpawner.getLocation());
            } else {
                Lang.send(player, "Spawners.Insufficient Funds",
                        new MiniMessagePlaceholder("cost", String.format("%.2f", cost)));
            }
        }, x, y);
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        String[] parts = str.split("-");
        StringBuilder result = new StringBuilder();
        for (String part : parts) {
            if (!result.isEmpty()) {
                result.append(" ");
            }
            result.append(part.substring(0, 1).toUpperCase())
                   .append(part.substring(1));
        }
        return result.toString();
    }

}
*/
public class SpawnerUpgradeGui {}
