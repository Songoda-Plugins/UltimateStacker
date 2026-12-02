package com.songoda.ultimatestacker.loot.gui;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.logging.Level;

/**
 * Helpers for moving loot editor mutations off Folia player regions.
 */
public final class LootEditorAsync {

    private LootEditorAsync() {
    }

    public static void edit(Player player, LootManager lootManager, Runnable mutation, Runnable onComplete) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(lootManager, "lootManager");
        Objects.requireNonNull(mutation, "mutation");
        Objects.requireNonNull(onComplete, "onComplete");

        Long sessionId = LootEditorSession.current(player);

        lootManager.editLootTablesAsync(mutation).whenComplete((ignored, failure) ->
                SchedulerUtils.runEntityTask(UltimateStacker.getInstance(), player, () -> {
                    if (!player.isOnline() || sessionId == null || !LootEditorSession.isCurrent(player, sessionId)) {
                        return;
                    }
                    if (failure != null) {
                        UltimateStacker.getInstance().getLogger().log(Level.SEVERE,
                                "Failed to apply or persist a mob loot editor change", failure);
                        Lang.send(player, "GUI.MobLoot.Editor.Save Failed");
                        return;
                    }
                    onComplete.run();
                }));
    }
}
