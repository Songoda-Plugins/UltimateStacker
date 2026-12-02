package com.songoda.ultimatestacker.loot.gui;

import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import com.songoda.ultimatestacker.api.modules.loot.LootTable;
import com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

@Component
public class MobLootEditorGui implements LootEditorNavigation {

    @Inject
    private LootManager mobLootService;

    @Inject
    private MobLootSelectorGui mobLootSelectorGui;

    @Inject
    private LootTableEditorGui lootTableEditorGui;

    @Inject
    private LootEntryEditorGui lootEntryEditorGui;

    public void openMainMenu(Player player) {
        openMainMenu(player, 0);
    }

    @Override
    public void openMainMenu(Player player, int page) {
        mobLootSelectorGui.open(player, page, this);
    }

    public void openLootListMenu(Player player, EntityType entityType, int page, int mainMenuPage) {
        LootTable table = mobLootService.getLootTable(entityType);
        openTable(player, table, LootEditorContext.forMobListPage(mainMenuPage).withTablePage(page));
    }

    public void openLootListMenu(Player player, String tableId, int page, int mainMenuPage) {
        LootTable table = mobLootService.getLootTable(tableId);
        openTable(player, table, LootEditorContext.forMobListPage(mainMenuPage).withTablePage(page));
    }

    public void openLootListMenu(Player player, LootTable table, int page, int mainMenuPage, LootTable parentTable, LootEntry parentEntry) {
        openTable(player, table, new LootEditorContext(mainMenuPage, page, parentTable, parentEntry));
    }

    @Override
    public void openTable(Player player, LootTable table, LootEditorContext context) {
        lootTableEditorGui.open(player, table, context, this);
    }

    public void openEditMenu(Player player, LootTable table, LootEntry entry, int lootListPage, int mainMenuPage, LootTable parentTable, LootEntry parentEntry) {
        openEntry(player, table, entry, new LootEditorContext(mainMenuPage, lootListPage, parentTable, parentEntry));
    }

    @Override
    public void openEntry(Player player, LootTable table, LootEntry entry, LootEditorContext context) {
        lootEntryEditorGui.open(player, table, entry, context, this);
    }
}
