package com.songoda.ultimatestacker.loot.gui;

import com.songoda.ultimatestacker.api.modules.loot.LootTable;
import com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry;

public record LootEditorContext(int mainMenuPage, int tablePage, LootTable parentTable, LootEntry parentEntry) {

    public static LootEditorContext forMobListPage(int mainMenuPage) {
        return new LootEditorContext(mainMenuPage, 0, null, null);
    }

    public LootEditorContext withTablePage(int tablePage) {
        return new LootEditorContext(mainMenuPage, tablePage, parentTable, parentEntry);
    }

    public LootEditorContext childOf(LootTable parentTable, LootEntry parentEntry) {
        return new LootEditorContext(mainMenuPage, 0, parentTable, parentEntry);
    }

    public LootEditorContext asRoot() {
        return new LootEditorContext(mainMenuPage, tablePage, null, null);
    }
}
