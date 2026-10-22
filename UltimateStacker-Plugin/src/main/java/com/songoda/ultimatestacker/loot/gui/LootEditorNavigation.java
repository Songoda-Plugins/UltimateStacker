package com.songoda.ultimatestacker.loot.gui;

import com.songoda.ultimatestacker.api.modules.loot.LootTable;
import com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry;
import org.bukkit.entity.Player;

public interface LootEditorNavigation {

    void openMainMenu(Player player, int page);

    void openTable(Player player, LootTable table, LootEditorContext context);

    void openEntry(Player player, LootTable table, LootEntry entry, LootEditorContext context);
}
