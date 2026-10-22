package com.songoda.ultimatestacker.loot.gui.entry;

import com.songoda.core.gui.Gui;
import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import com.songoda.ultimatestacker.api.modules.loot.LootTable;
import com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry;
import com.songoda.ultimatestacker.config.MobLootGuiConfig;
import com.songoda.ultimatestacker.loot.DropCondition;
import com.songoda.ultimatestacker.loot.gui.LootEditorAsync;
import com.songoda.ultimatestacker.loot.gui.LootEditorContext;
import com.songoda.ultimatestacker.loot.gui.LootEditorNavigation;
import com.songoda.ultimatestacker.loot.gui.MobLootGuiLayout;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@Getter
@RequiredArgsConstructor
public final class LootEntryEditorContext {

    private final Player player;
    private final Gui gui;
    private final LootTable table;
    private final LootEntry entry;
    private final LootEditorContext navigationContext;
    private final LootEditorNavigation navigation;
    private final EntityType entityType;
    private final LootManager lootManager;
    private final MobLootGuiConfig.Menu layout;
    private int slotX = 1;
    private int slotY = 1;

    public boolean isConditionRelevant(DropCondition condition) {
        return condition.isRelevant(entityType, entry.getConditions());
    }

    public void toggleCondition(String itemId, DropCondition condition, ItemStack item, int x, int y) {
        boolean enabled = entry.hasCondition(condition.name());
        Material configuredMaterial = MobLootGuiLayout.material(layout, itemId, item.getType());
        if (!enabled) {
            configuredMaterial = MobLootGuiLayout.offMaterial(layout, itemId, configuredMaterial);
        }
        item.setType(configuredMaterial);
        gui.addItem(item, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            LootEditorAsync.edit(player, lootManager, () -> {
                if (enabled) {
                    entry.removeCondition(condition.name());
                } else {
                    entry.addCondition(condition.name());
                }
            }, () -> navigation.openEntry(player, table, entry, navigationContext));
        }, x, y);
    }

    public void setSlot(int x, int y) {
        this.slotX = x;
        this.slotY = y;
    }
}
