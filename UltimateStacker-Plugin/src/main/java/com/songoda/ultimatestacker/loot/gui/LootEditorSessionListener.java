package com.songoda.ultimatestacker.loot.gui;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.vinject.annotation.RegisterListener;
import com.songoda.ultimatestacker.UltimateStacker;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerQuitEvent;

@RegisterListener
public final class LootEditorSessionListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player) {
            LootEditorSession.invalidate(player);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }

        Long sessionId = LootEditorSession.current(player);
        if (sessionId == null) {
            return;
        }
        SchedulerUtils.runEntityTaskLater(UltimateStacker.getInstance(), player,
                () -> LootEditorSession.invalidate(player, sessionId), 1L);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        LootEditorSession.invalidate(event.getPlayer());
    }
}
