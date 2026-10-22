package com.songoda.ultimatestacker.loot.gui.entry.condition;

import com.songoda.core.gui.Gui;
import com.songoda.core.gui.ItemStackBuilder;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import com.songoda.ultimatestacker.api.modules.loot.LootTable;
import com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry;
import com.songoda.ultimatestacker.config.MobLootGuiConfig;
import com.songoda.ultimatestacker.loot.DropCondition;
import com.songoda.ultimatestacker.loot.gui.LootEditorAsync;
import com.songoda.ultimatestacker.loot.gui.LootEditorContext;
import com.songoda.ultimatestacker.loot.gui.LootEditorInput;
import com.songoda.ultimatestacker.loot.gui.LootEditorNavigation;
import com.songoda.ultimatestacker.loot.gui.MobLootGuiLayout;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryEditorContext;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryEditorElement;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryGuiUtils;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryGuiUtils.SlotCursor;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryGuiUtils.ValueCondition;
import net.kyori.adventure.text.Component;
import net.vortexdevelopment.vinject.annotation.component.Element;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

@Element(priority = 300)
public class LootEntryAdvancedConditionElement implements LootEntryEditorElement {
    @Override
    public void render(LootEntryEditorContext editorContext) {
        Player player = editorContext.getPlayer();
        Gui gui = editorContext.getGui();
        LootTable table = editorContext.getTable();
        LootEntry entry = editorContext.getEntry();
        LootEditorContext context = editorContext.getNavigationContext();
        LootEditorNavigation navigation = editorContext.getNavigation();
        LootManager mobLootService = editorContext.getLootManager();
        SlotCursor slotCursor = new SlotCursor(editorContext);

        // Looting Min/Max Amount Range
        ItemStack lootingAmountItem = new ItemStackBuilder()
                .setType(Material.GLOWSTONE_DUST)
                .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Looting Amount Range"),
                        new MiniMessagePlaceholder("min", AdventureUtils.formatComponent("<secondary-color>" + entry.getLootingMin())),
                        new MiniMessagePlaceholder("max", AdventureUtils.formatComponent("<secondary-color>" + entry.getLootingMax())))
                .build();
        AdventureUtils.appendItemLore(lootingAmountItem, List.of(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Click To Set Looting Amount"))));
        LootEntryGuiUtils.addIntegerRangeInput(editorContext, slotCursor, "looting-amount-range", lootingAmountItem,
                Lang.getString("GUI.MobLoot.Editor.Enter Looting Amount Range"),
                (min, max) -> {
                    entry.setLootingMin(min);
                    entry.setLootingMax(max);
                });

        // Vehicle check
        LootEntryGuiUtils.addValueConditions(editorContext, slotCursor, List.of(
                new ValueCondition("required-vehicle", conditionContext -> true, DropCondition.VEHICLE.name() + ":", Material.SADDLE,
                        Lang.getString("GUI.MobLoot.Editor.Required Vehicle"), "vehicle",
                        Lang.getString("GUI.MobLoot.Editor.Click To Set Required Vehicle"),
                        Lang.getString("GUI.MobLoot.Editor.Enter Required Vehicle"))
        ));

        // Child Loot Amount Range
        if (entry.getChildLootId() != null || entry.getChildLoot() != null) {
            ItemStack childAmountItem = new ItemStackBuilder()
                    .setType(Material.CHEST)
                    .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Child Loot Amount Range"),
                            new MiniMessagePlaceholder("min", AdventureUtils.formatComponent("<secondary-color>" + entry.getMinChildDrops())),
                            new MiniMessagePlaceholder("max", AdventureUtils.formatComponent("<secondary-color>" + entry.getMaxChildDrops())))
                    .build();
            AdventureUtils.appendItemLore(childAmountItem, List.of(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Click To Set Child Loot Amount"))));
            LootEntryGuiUtils.addIntegerRangeInput(editorContext, slotCursor, "child-loot-amount-range", childAmountItem,
                    Lang.getString("GUI.MobLoot.Editor.Enter Child Loot Range"),
                    (min, max) -> {
                        entry.setMinChildDrops(min);
                        entry.setMaxChildDrops(max);
                    });
        }

        // PDC Condition Manager (Bottom Left Border - x=0, y=4)
        List<String> pdcConditions = entry.getConditions().stream().filter(c -> c.startsWith("PDC:")).toList();

        ItemStack pdcIcon = new ItemStackBuilder()
                .setType(MobLootGuiLayout.material(editorContext.getLayout(), "pdc-conditions", Material.NAME_TAG))
                .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Pdc Conditions"))
                .build();

        List<Component> pdcLore = new ArrayList<>();
        if (pdcConditions.isEmpty()) {
            pdcLore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.No Conditions")));
        } else {
            for (String cond : pdcConditions) {
                String display = cond.substring(4); // Remove PDC:
                pdcLore.add(AdventureUtils.formatComponent("<secondary-color>- <secondary-color>" + display));
            }
        }
        pdcLore.add(Component.empty());
        pdcLore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Add Pdc Condition")));
        pdcLore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Clear Pdc Conditions")));

        AdventureUtils.appendItemLore(pdcIcon, pdcLore);

        MobLootGuiConfig.Item pdcItem = editorContext.getLayout().item("pdc-conditions");
        List<String> conditionLines = pdcConditions.stream().map(condition -> "<secondary-color>- " + condition.substring(4)).toList();
        MobLootGuiLayout.applyText(editorContext.getLayout(), "pdc-conditions", pdcIcon,
                new MiniMessagePlaceholder("conditions", AdventureUtils.formatComponent(
                        conditionLines.isEmpty() ? Lang.getString("GUI.MobLoot.Editor.None") : String.join("<newline>", conditionLines))));
        gui.addItem(pdcIcon, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            if (event.isRightClick()) {
                LootEditorAsync.edit(player, mobLootService,
                        () -> entry.getConditions().removeIf(c -> c.startsWith("PDC:")),
                        () -> navigation.openEntry(player, table, entry, context));
                return;
            }

            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Enter Pdc Condition")), player);
            AdventureUtils.sendMessage(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Pdc Condition Example")), player);

            LootEditorInput.awaitInput(player, input -> {
                if (!input.contains(":")) {
                    AdventureUtils.sendMessage(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Invalid Pdc Condition")), player);
                    navigation.openEntry(player, table, entry, context);
                    return;
                }

                String fullCond = "PDC:" + input.trim();
                LootEditorAsync.edit(player, mobLootService, () -> entry.addCondition(fullCond),
                        () -> navigation.openEntry(player, table, entry, context));
            });
        }, pdcItem == null ? 8 : pdcItem.getX(), pdcItem == null ? 5 : pdcItem.getY());

        slotCursor.savePosition(editorContext);
    }
}
