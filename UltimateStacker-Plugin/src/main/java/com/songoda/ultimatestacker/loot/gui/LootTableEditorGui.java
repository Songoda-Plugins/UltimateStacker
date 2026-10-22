package com.songoda.ultimatestacker.loot.gui;

import com.songoda.core.gui.Gui;
import com.songoda.core.gui.ItemStackBuilder;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import com.songoda.ultimatestacker.api.modules.loot.LootTable;
import com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry;
import com.songoda.ultimatestacker.config.LootTablesConfig;
import com.songoda.ultimatestacker.config.MobLootGuiConfig;
import com.songoda.ultimatestacker.config.MobsConfig;
import com.songoda.ultimatestacker.config.item.MobSetting;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryGuiUtils;
import net.kyori.adventure.text.Component;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@net.vortexdevelopment.vinject.annotation.component.Component
public class LootTableEditorGui {
    @Inject
    private MobsConfig mobsConfig;

    @Inject
    private LootManager mobLootService;

    @Inject
    private MobLootGuiConfig guiConfig;

    public void open(Player player, LootTable table, LootEditorContext context, LootEditorNavigation navigation) {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            openLocked(player, table, context, navigation);
        }
    }

    private void openLocked(Player player, LootTable table, LootEditorContext context, LootEditorNavigation navigation) {
        int page = context.tablePage();
        int mainMenuPage = context.mainMenuPage();
        LootTable parentTable = context.parentTable();
        LootEntry parentEntry = context.parentEntry();
        MobLootGuiConfig.Menu settings = guiConfig.getTableEditor();
        String tableId = table.getId() == null ? "" : table.getId();

        Gui gui = new Gui(AdventureUtils.formatComponent(settings.getTitle(), new MiniMessagePlaceholder("table", tableId)),
                Math.max(1, Math.min(6, settings.getRows())));

        // Add border
        gui.fillBorder(new ItemStack(MobLootGuiLayout.material(settings.getFiller(), Material.BLACK_STAINED_GLASS_PANE)));

        // Info Book (Top Center Border - y=0)
        ItemStack infoButton = new ItemStackBuilder()
                .setType(MobLootGuiLayout.material(settings, "help", Material.BOOK))
                .setDisplayName(MobLootGuiLayout.name(settings, "help", Lang.getString("GUI.MobLoot.Editor.How To Add Loot")))
                .build();

        List<Component> infoLore = MobLootGuiLayout.lore(settings, "help", List.of(
                AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Add Item Instruction")),
                AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Add Item Instruction Continued")),
                Component.empty(),
                AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Edit Entry Instruction")),
                AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Delete Entry Instruction"))));

        if (infoButton.hasItemMeta()) {
            AdventureUtils.formatItemLore(infoButton, infoLore);
        }
        MobLootGuiLayout.applyText(settings, "help", infoButton);
        gui.addItem(infoButton, (event, gui1, guiItem) -> event.setCancelled(true),
                MobLootGuiLayout.x(settings, "help", 4), MobLootGuiLayout.y(settings, "help", 0));

        // Exp Editor (Top Right Border - y=0)
        ItemStack expIcon = new ItemStackBuilder()
                .setType(MobLootGuiLayout.material(settings, "experience", Material.EXPERIENCE_BOTTLE))
                .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Set Experience"))
                .setLore("")
                .build();

        List<Component> expLore = new ArrayList<>();
        boolean hasExperienceRange = table.getExpMin() != null && table.getExpMax() != null;
        expLore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Current Experience"),
                new MiniMessagePlaceholder("experience", AdventureUtils.formatComponent(formatRange(table.getExpMin(), table.getExpMax(), Lang.getString("GUI.MobLoot.Editor.Vanilla Default")) + (hasExperienceRange ? " " + Lang.getString("GUI.MobLoot.Editor.Experience Suffix") : "")))));
        expLore.add(Component.empty());
        expLore.addAll(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Change Experience"), Lang.getString("GUI.MobLoot.Editor.Reset Experience")));

        AdventureUtils.appendItemLore(expIcon, expLore);
        MobLootGuiLayout.applyText(settings, "experience", expIcon,
                new MiniMessagePlaceholder("experience", AdventureUtils.formatComponent(formatRange(table.getExpMin(), table.getExpMax(), Lang.getString("GUI.MobLoot.Editor.Vanilla Default")) + (hasExperienceRange ? " " + Lang.getString("GUI.MobLoot.Editor.Experience Suffix") : ""))));

        gui.addItem(expIcon, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) {
                return;
            }
            event.setCancelled(true);

            // Check for shift click to reset
            if (event.isShiftClick()) {
                LootEditorAsync.edit(player, mobLootService, () -> {
                    table.setExpMin(null);
                    table.setExpMax(null);
                }, () -> navigation.openTable(player, table, context));
                return;
            }

            player.closeInventory();

            Lang.send(player, "General.Plugin Prefix");
            awaitRangeInput(player, table, context, navigation,
                    Lang.getString("GUI.MobLoot.Editor.Enter Experience Range"),
                    range -> {
                        LootEditorAsync.edit(player, mobLootService, () -> {
                            table.setExpMin(range.min());
                            table.setExpMax(range.max());
                        }, () -> navigation.openTable(player, table, context));
                    });
        }, MobLootGuiLayout.x(settings, "experience", 8), MobLootGuiLayout.y(settings, "experience", 0));

        // Edit Table Conditions / Parent Entry (Slot 6,0)
        if (parentEntry != null) {
            ItemStack conditionBtn = new ItemStackBuilder()
                    .setType(MobLootGuiLayout.material(settings, "table-conditions", Material.WRITABLE_BOOK))
                    .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Edit Table Conditions"))
                    .build();

            List<Component> condLore = new ArrayList<>();
            condLore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Table Conditions Description")));
            condLore.add(Component.empty());
            if (parentEntry.getConditions().isEmpty()) {
                condLore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.No Conditions")));
            } else {
                for (String cond : parentEntry.getConditions()) {
                    condLore.add(AdventureUtils.formatComponent("<secondary-color>- " + cond));
                }
            }
            condLore.add(Component.empty());
            condLore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Edit Table Conditions Lore")));

            AdventureUtils.formatItemLore(conditionBtn, condLore);
            String conditionLines = parentEntry.getConditions().isEmpty()
                    ? Lang.getString("GUI.MobLoot.Editor.None")
                    : String.join("<newline>", parentEntry.getConditions().stream().map(condition -> "<secondary-color>- " + condition).toList());
            MobLootGuiLayout.applyText(settings, "table-conditions", conditionBtn,
                    new MiniMessagePlaceholder("conditions", AdventureUtils.formatComponent(conditionLines)));

            gui.addItem(conditionBtn, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) {
                    return;
                }
                event.setCancelled(true);
                navigation.openEntry(player, parentTable, parentEntry, context.asRoot());
            }, MobLootGuiLayout.x(settings, "table-conditions", 6), MobLootGuiLayout.y(settings, "table-conditions", 0));
        }

        // Sub-Table Rolls (Top Left Border - y=0)
        // Only show for child tables (or sub-tables) that are being edited
        boolean hasRolls = table.getRollsMin() != null && table.getRollsMax() != null;
        Material rollsIcon = hasRolls
                ? MobLootGuiLayout.material(settings, "rolls", Material.GOLD_INGOT)
                : MobLootGuiLayout.offMaterial(settings, "rolls", Material.IRON_INGOT);
        ItemStack rollsButton = new ItemStackBuilder()
                .setType(rollsIcon)
                .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Set Successful Rolls"))
                .build();

        List<Component> rollsLore = new ArrayList<>();
        String currentRolls = formatRange(table.getRollsMin(), table.getRollsMax(), Lang.getString("GUI.MobLoot.Editor.Unset Roll All"));
        rollsLore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Current Rolls"), new MiniMessagePlaceholder("rolls", AdventureUtils.formatComponent(currentRolls))));
        rollsLore.add(Component.empty());
        rollsLore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Set Maximum Rolls")));
        rollsLore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Independent Rolls")));

        AdventureUtils.appendItemLore(rollsButton, rollsLore);
        MobLootGuiLayout.applyText(settings, "rolls", rollsButton,
                new MiniMessagePlaceholder("rolls", AdventureUtils.formatComponent(currentRolls)));

        gui.addItem(rollsButton, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) {
                return;
            }
            event.setCancelled(true);
            player.closeInventory();
            awaitRangeInput(player, table, context, navigation,
                    Lang.getString("GUI.MobLoot.Editor.Enter Maximum Rolls"),
                    range -> {
                        LootEditorAsync.edit(player, mobLootService, () -> {
                            if (range.min() <= 0) {
                                table.setRollsMin(null);
                                table.setRollsMax(null);
                            } else {
                                table.setRollsMin(range.min());
                                table.setRollsMax(range.max());
                            }
                        }, () -> navigation.openTable(player, table, context));
                    });
        }, MobLootGuiLayout.x(settings, "rolls", 0), MobLootGuiLayout.y(settings, "rolls", 0));

        // Entity Custom Loot Toggle (Top Border - x=2, y=0)
        EntityType typeForToggle = LootEditorUtils.getEffectiveEntityType(table, parentTable);
        if (typeForToggle != null) {
            MobSetting setting = mobsConfig.getSettings(typeForToggle);
            if (setting != null) {
                boolean enabled = setting.isCustomLootEnabled();
                ItemStack toggleBtn = new ItemStackBuilder()
                        .setType(enabled
                                ? MobLootGuiLayout.material(settings, "custom-loot", Material.EMERALD_BLOCK)
                                : MobLootGuiLayout.offMaterial(settings, "custom-loot", Material.REDSTONE_BLOCK))
                        .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Custom Loot Enabled"), new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(Lang.getString(enabled ? "GUI.MobLoot.Editor.Enabled" : "GUI.MobLoot.Editor.Disabled"))))
                        .build();
                AdventureUtils.appendItemLore(toggleBtn, List.of(
                        AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Toggle Custom Loot"))
                ));
                MobLootGuiLayout.applyText(settings, "custom-loot", toggleBtn,
                        new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(Lang.getString(enabled ? "GUI.MobLoot.Editor.Enabled" : "GUI.MobLoot.Editor.Disabled"))));
                gui.addItem(toggleBtn, (event, gui1, guiItem) -> {
                    if (event.getClickedInventory() != event.getView().getTopInventory()) {
                        return;
                    }
                    event.setCancelled(true);
                    LootEditorAsync.edit(player, mobLootService, () -> {
                        setting.setCustomLootEnabled(!enabled);
                        ConfigurationContainer.getInstance().saveConfig(MobsConfig.class);
                    }, () -> navigation.openTable(player, table, context));
                }, MobLootGuiLayout.x(settings, "custom-loot", 2), MobLootGuiLayout.y(settings, "custom-loot", 0));
            }
        }

        // Add loot entries
        List<? extends LootEntry> entries = table.getEntries();

        int itemsPerPage = Math.max(1, settings.getItemsPerPage());
        int columns = Math.max(1, settings.getColumns());
        int itemStartX = MobLootGuiLayout.x(settings, "loot-entry", settings.getItemStartX());
        int itemStartY = MobLootGuiLayout.y(settings, "loot-entry", settings.getItemStartY());
        int maxPages = (int) Math.ceil((double) entries.size() / itemsPerPage);
        int start = page * itemsPerPage;
        int end = Math.min(start + itemsPerPage, entries.size());

        for (int i = start; i < end; i++) {
            LootEntry entry = entries.get(i);
            int index = i - start;
            int x = (index % columns) + itemStartX;
            int y = (index / columns) + itemStartY;

            ItemStack baseDisplayItem;
            List<Component> lore = new ArrayList<>();

            boolean isChild = entry.getChildLootId() != null || entry.getChildLoot() != null;
            if (isChild) {
                // Child Loot Display
                baseDisplayItem = new ItemStack(MobLootGuiLayout.material(settings, "loot-entry", Material.CHEST));
                String childName = entry.getChildLootId() != null ? entry.getChildLootId() : (entry.getChildLoot() != null && entry.getChildLoot().getId() != null ? entry.getChildLoot().getId() : Lang.getString("GUI.MobLoot.Editor.Inlined Table"));
                AdventureUtils.formatItemName(baseDisplayItem, AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Child Loot"), new MiniMessagePlaceholder("name", AdventureUtils.formatComponent("<secondary-color>" + childName))));

                lore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Drop Chance"), new MiniMessagePlaceholder("chance", AdventureUtils.formatComponent("<white>" + (int) (entry.getDropChance() * 100) + "%"))));
                lore.add(Component.empty());
                lore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Open Child Loot")));
            } else {
                // Regular Item Display
                baseDisplayItem = entry.getItem();

                lore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Drop Chance"), new MiniMessagePlaceholder("chance", AdventureUtils.formatComponent("<secondary-color>" + (int) (entry.getDropChance() * 100) + "%"))));
                lore.add(Component.empty());
                lore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Edit Entry")));
            }
            lore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Delete Entry")));

            // Keep the GUI display item separate from the actual loot item data.
            ItemStack displayItem = baseDisplayItem.clone();
            List<Component> combinedLore = new ArrayList<>();
            List<Component> originalLore = List.of();
            if (displayItem.getItemMeta() != null) {
                List<Component> existingLore = displayItem.getItemMeta().lore();
                if (existingLore != null && !existingLore.isEmpty()) {
                    originalLore = existingLore;
                    combinedLore.addAll(existingLore);
                    combinedLore.add(Component.empty());
                }
            }
            combinedLore.addAll(lore);
            AdventureUtils.formatItemLore(displayItem, combinedLore);
            Component entryDisplayName = displayItem.getItemMeta() == null || displayItem.getItemMeta().displayName() == null
                    ? Component.text(displayItem.getType().name()) : displayItem.getItemMeta().displayName();
            Component entryLore = Component.empty();
            for (int loreIndex = 0; loreIndex < originalLore.size(); loreIndex++) {
                if (loreIndex > 0) {
                    entryLore = entryLore.append(Component.newline());
                }
                entryLore = entryLore.append(originalLore.get(loreIndex));
            }
            if (!originalLore.isEmpty()) {
                entryLore = entryLore.append(Component.newline()).append(Component.empty()).append(Component.newline());
            }
            Component chance = AdventureUtils.formatComponent((isChild ? "<white>" : "<secondary-color>")
                    + (int) (entry.getDropChance() * 100) + "%");
            Component action = AdventureUtils.formatComponent(Lang.getString(isChild
                    ? "GUI.MobLoot.Editor.Open Child Loot" : "GUI.MobLoot.Editor.Edit Entry"));
            MobLootGuiLayout.applyText(settings, "loot-entry", displayItem,
                    new MiniMessagePlaceholder("item-name", entryDisplayName),
                    new MiniMessagePlaceholder("name", entryDisplayName),
                    new MiniMessagePlaceholder("chance", chance),
                    new MiniMessagePlaceholder("action", action),
                    new MiniMessagePlaceholder("item-lore", entryLore));

            gui.addItem(displayItem, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) {
                    return;
                }
                event.setCancelled(true);
                if (event.isRightClick()) {
                    LootEditorAsync.edit(player, mobLootService, () -> table.removeEntry(entry),
                            () -> navigation.openTable(player, table, context));
                    return;
                }

                String childLootId;
                LootTable childTable;
                synchronized (LootTablesConfig.MUTATION_LOCK) {
                    childLootId = entry.getChildLootId();
                    childTable = entry.getChildLoot();
                }

                if (childLootId != null || childTable != null) {
                    // Open Child Loot
                    if (childTable == null) {
                        childTable = mobLootService.getLootTable(childLootId);
                    }
                    navigation.openTable(player, childTable, context.childOf(table, entry));
                } else {
                    navigation.openEntry(player, table, entry, context);
                }
            }, x, y);
        }

        // Add inventory click handler for adding items
        gui.setOnBottomClick((InventoryClickEvent event) -> {
            event.setCancelled(true);
            ItemStack clickedItem = event.getCurrentItem();
            if (clickedItem != null && clickedItem.getType() != Material.AIR) {
                com.songoda.ultimatestacker.loot.LootEntry newEntry = new com.songoda.ultimatestacker.loot.LootEntry();
                newEntry.setItem(clickedItem.clone());
                newEntry.setChance(0.1);
                newEntry.setMinAmount(1);
                newEntry.setMaxAmount(clickedItem.getAmount());

                LootEditorAsync.edit(player, mobLootService, () -> table.addEntry(newEntry),
                        () -> navigation.openTable(player, table, context));
            }
        });

        // Create Child Loot Button (Bottom Right)
        ItemStack childLootBtn = new ItemStackBuilder()
                .setType(MobLootGuiLayout.material(settings, "create-child-table", Material.ENDER_CHEST))
                .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Create Child Loot Table"))
                .build();
        MobLootGuiLayout.applyText(settings, "create-child-table", childLootBtn);
        gui.addItem(childLootBtn, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Enter Child Loot Id")), player);
            LootEditorInput.awaitInput(player, (id) -> {
                if (id == null || id.equalsIgnoreCase("cancel")) {
                    navigation.openTable(player, table, context);
                    return;
                }
                if (id.isEmpty()) {
                    return;
                }

                com.songoda.ultimatestacker.loot.LootEntry childEntry = new com.songoda.ultimatestacker.loot.LootEntry();
                childEntry.setChildLootId(id);
                childEntry.setChance(1.0);

                LootEditorAsync.edit(player, mobLootService, () -> {
                    mobLootService.getLootTable(id); // Ensure creation
                    table.addEntry(childEntry);
                }, () -> navigation.openTable(player, table, context));
            });
        }, MobLootGuiLayout.x(settings, "create-child-table", 8), MobLootGuiLayout.y(settings, "create-child-table", 5));

        // Pagination buttons
        if (page > 0) {
            ItemStack prevButton = new ItemStackBuilder()
                    .setType(MobLootGuiLayout.material(settings, "previous-page", Material.ARROW))
                    .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Previous Page"))
                    .build();
            MobLootGuiLayout.applyText(settings, "previous-page", prevButton);
            gui.addItem(prevButton, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) {
                    return;
                }
                event.setCancelled(true);
                navigation.openTable(player, table, context.withTablePage(page - 1));
            }, MobLootGuiLayout.x(settings, "previous-page", 2), MobLootGuiLayout.y(settings, "previous-page", 5));
        }

        if (page < maxPages - 1) {
            ItemStack nextButton = new ItemStackBuilder()
                    .setType(MobLootGuiLayout.material(settings, "next-page", Material.ARROW))
                    .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Next Page"))
                    .build();
            MobLootGuiLayout.applyText(settings, "next-page", nextButton);
            gui.addItem(nextButton, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) {
                    return;
                }
                event.setCancelled(true);
                navigation.openTable(player, table, context.withTablePage(page + 1));
            }, MobLootGuiLayout.x(settings, "next-page", 6), MobLootGuiLayout.y(settings, "next-page", 5));
        }

        // Back button
        String backName = MobLootGuiLayout.name(settings, "back", Lang.getString("GUI.Back Button Name"));
        ItemStack backButton = new ItemStackBuilder()
                .setType(MobLootGuiLayout.material(settings, "back", Material.BARRIER))
                .setDisplayName(backName)
                .build();
        MobLootGuiLayout.applyText(settings, "back", backButton);

        gui.addItem(backButton, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) {
                return;
            }
            event.setCancelled(true);
            if (parentTable != null) {
                navigation.openTable(player, parentTable, context.asRoot().withTablePage(0));
            } else {
                navigation.openMainMenu(player, mainMenuPage);
            }
        }, MobLootGuiLayout.x(settings, "back", 4), MobLootGuiLayout.y(settings, "back", 5));

        gui.open(player);
        LootEditorSession.begin(player);
    }

    private void awaitRangeInput(Player player, LootTable table, LootEditorContext context,
                                 LootEditorNavigation navigation, String prompt, Consumer<LootEntryGuiUtils.IntegerRange> onRangeEntered) {
        AdventureUtils.sendMessage(AdventureUtils.formatComponent(prompt), player);
        LootEditorInput.awaitInput(player, input -> {
            if (input == null || input.equalsIgnoreCase("cancel")) {
                navigation.openTable(player, table, context);
                return;
            }

            try {
                LootEntryGuiUtils.IntegerRange range = LootEntryGuiUtils.parseIntegerRange(input);
                LootEditorAsync.edit(player, mobLootService, () -> onRangeEntered.accept(range),
                        () -> navigation.openTable(player, table, context));
            } catch (NumberFormatException exception) {
                Lang.send(player, "General.Invalid Number");
                navigation.openTable(player, table, context);
            }
        });
    }

    private String formatRange(Integer min, Integer max, String unsetText) {
        if (min == null || max == null) {
            return unsetText;
        }
        return min.equals(max) ? String.valueOf(min) : min + " - " + max;
    }
}
