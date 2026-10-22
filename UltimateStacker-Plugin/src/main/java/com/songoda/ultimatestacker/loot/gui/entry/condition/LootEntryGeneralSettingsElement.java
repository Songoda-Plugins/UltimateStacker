package com.songoda.ultimatestacker.loot.gui.entry.condition;

import com.songoda.core.gui.ItemStackBuilder;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import com.songoda.ultimatestacker.api.modules.loot.LootTable;
import com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry;
import com.songoda.ultimatestacker.loot.DropCondition;
import com.songoda.ultimatestacker.loot.gui.LootEditorAsync;
import com.songoda.ultimatestacker.loot.gui.LootEditorContext;
import com.songoda.ultimatestacker.loot.gui.LootEditorInput;
import com.songoda.ultimatestacker.loot.gui.LootEditorNavigation;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryEditorContext;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryEditorElement;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryGuiUtils;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryGuiUtils.SlotCursor;
import net.vortexdevelopment.vinject.annotation.component.Element;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

@Element(priority = 0)
public class LootEntryGeneralSettingsElement implements LootEntryEditorElement {

    @Override
    public void render(LootEntryEditorContext editorContext) {
        Player player = editorContext.getPlayer();
        LootTable table = editorContext.getTable();
        LootEntry entry = editorContext.getEntry();
        LootEditorContext context = editorContext.getNavigationContext();
        LootEditorNavigation navigation = editorContext.getNavigation();
        LootManager mobLootService = editorContext.getLootManager();
        SlotCursor slotCursor = new SlotCursor(editorContext);

        // Drop chance
        String dropChanceName = Lang.getString("GUI.MobLoot.Drop Chance");
        ItemStack dropChanceItem = new ItemStackBuilder()
                .setType(Material.EXPERIENCE_BOTTLE)
                .setDisplayName(dropChanceName, new MiniMessagePlaceholder("chance", AdventureUtils.formatComponent("<secondary-color>" + (entry.getDropChance() * 100))))
                .build();

        AdventureUtils.appendItemLore(dropChanceItem, List.of(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Click To Set Chance"))));

        slotCursor.add("drop-chance", dropChanceItem, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) {
                return;
            }
            event.setCancelled(true);
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Enter Drop Chance")), player);
            LootEditorInput.awaitInput(player, input -> {
                if (input == null || input.equalsIgnoreCase("cancel")) {
                    navigation.openEntry(player, table, entry, context);
                    return;
                }
                try {
                    double val = Double.parseDouble(input.replace("%", "").trim());
                    val = val / 100.0;
                    val = Math.max(0.0, Math.min(1.0, val));
                    double chance = val;
                    LootEditorAsync.edit(player, mobLootService, () -> entry.setChance(chance),
                            () -> navigation.openEntry(player, table, entry, context));
                } catch (NumberFormatException e) {
                    Lang.send(player, "General.Invalid Number");
                    navigation.openEntry(player, table, entry, context);
                }
            });
        });

        // Require player damage toggle
        boolean requireDamage = entry.hasCondition(DropCondition.REQUIRE_PLAYER_DAMAGE.name());
        String damageName = Lang.getString("GUI.MobLoot.Require Player Damage");
        ItemStack damageItem = new ItemStackBuilder()
                .setType(Material.IRON_SWORD)
                .setDisplayName(damageName, new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(Lang.getString(requireDamage ? "GUI.MobLoot.Editor.Enabled" : "GUI.MobLoot.Editor.Disabled"))))
                .build();
        slotCursor.addToggle("require-player-damage", editorContext, DropCondition.REQUIRE_PLAYER_DAMAGE, damageItem);

        // Require player kill toggle
        boolean requireKill = entry.hasCondition(DropCondition.REQUIRE_PLAYER_KILL.name());
        String killName = Lang.getString("GUI.MobLoot.Require Player Kill");
        ItemStack killItem = new ItemStackBuilder()
                .setType(Material.DIAMOND_SWORD)
                .setDisplayName(killName, new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(Lang.getString(requireKill ? "GUI.MobLoot.Editor.Enabled" : "GUI.MobLoot.Editor.Disabled"))))
                .build();
        slotCursor.addToggle("require-player-kill", editorContext, DropCondition.REQUIRE_PLAYER_KILL, killItem);

        // Require looting toggle
        boolean requireLooting = entry.hasCondition(DropCondition.REQUIRE_LOOTING.name());
        ItemStack lootingToggleItem = new ItemStackBuilder()
                .setType(Material.GOLDEN_SWORD)
                .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Require Looting"), new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(Lang.getString(requireLooting ? "GUI.MobLoot.Editor.Enabled" : "GUI.MobLoot.Editor.Disabled"))))
                .build();
        slotCursor.addToggle("require-looting", editorContext, DropCondition.REQUIRE_LOOTING, lootingToggleItem);

        // Adult only toggle
        boolean isAdultOnly = entry.hasCondition(DropCondition.IS_ADULT.name());
        ItemStack adultOnlyItem = new ItemStackBuilder()
                .setType(Material.WHEAT)
                .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Adult Only"), new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(Lang.getString(isAdultOnly ? "GUI.MobLoot.Editor.Enabled" : "GUI.MobLoot.Editor.Disabled"))))
                .build();
        slotCursor.add("adult-only", adultOnlyItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            LootEditorAsync.edit(player, mobLootService, () -> {
                if (isAdultOnly) {
                    entry.removeCondition(DropCondition.IS_ADULT.name());
                } else {
                    entry.addCondition(DropCondition.IS_ADULT.name());
                    entry.removeCondition(DropCondition.IS_BABY.name());
                }
            }, () -> navigation.openEntry(player, table, entry, context));
        });

        // Baby only toggle
        boolean isBabyOnly = entry.hasCondition(DropCondition.IS_BABY.name());
        ItemStack babyOnlyItem = new ItemStackBuilder()
                .setType(Material.EGG)
                .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Baby Only"), new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(Lang.getString(isBabyOnly ? "GUI.MobLoot.Editor.Enabled" : "GUI.MobLoot.Editor.Disabled"))))
                .build();
        slotCursor.add("baby-only", babyOnlyItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            LootEditorAsync.edit(player, mobLootService, () -> {
                if (isBabyOnly) {
                    entry.removeCondition(DropCondition.IS_BABY.name());
                } else {
                    entry.addCondition(DropCondition.IS_BABY.name());
                    entry.removeCondition(DropCondition.IS_ADULT.name());
                }
            }, () -> navigation.openEntry(player, table, entry, context));
        });

        // Min stack size
        String minStackName = Lang.getString("GUI.MobLoot.Min Stack Size");
        ItemStack minStackItem = new ItemStackBuilder()
                .setType(Material.STONE)
                .setDisplayName(minStackName, new MiniMessagePlaceholder("size", AdventureUtils.formatComponent("<secondary-color>" + entry.getMinStackSize())))
                .build();
        slotCursor.add("min-stack-size", minStackItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            int current = entry.getMinStackSize();
            boolean leftClick = event.isLeftClick();
            boolean rightClick = event.isRightClick();
            LootEditorAsync.edit(player, mobLootService, () -> {
                if (leftClick) {
                    entry.setMinStackSize(current + 1);
                } else if (rightClick) {
                    entry.setMinStackSize(Math.max(1, current - 1));
                }
            }, () -> navigation.openEntry(player, table, entry, context));
        });

        // Min/Max Amount editing
        ItemStack amountItem = new ItemStackBuilder()
                .setType(Material.CHEST)
                .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Min Max Amount"),
                        new MiniMessagePlaceholder("min", AdventureUtils.formatComponent("<secondary-color>" + entry.getMinAmount())),
                        new MiniMessagePlaceholder("max", AdventureUtils.formatComponent("<secondary-color>" + entry.getMaxAmount())))
                .build();

        AdventureUtils.appendItemLore(amountItem, List.of(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Click To Set Amount"))));

        slotCursor.add("amount-range", amountItem, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) {
                return;
            }
            event.setCancelled(true);
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Enter Amount Range")), player);
            LootEditorInput.awaitInput(player, input -> {
                if (input == null || input.equalsIgnoreCase("cancel")) {
                    navigation.openEntry(player, table, entry, context);
                    return;
                }
                try {
                    LootEntryGuiUtils.IntegerRange range = LootEntryGuiUtils.parseIntegerRange(input);
                    LootEditorAsync.edit(player, mobLootService, () -> {
                        entry.setMinAmount(range.min());
                        entry.setMaxAmount(range.max());
                    }, () -> navigation.openEntry(player, table, entry, context));
                } catch (Exception e) {
                    Lang.send(player, "General.Invalid Number");
                    navigation.openEntry(player, table, entry, context);
                }
            });
        });

        // Per stack scaling toggle
        String scalingName = Lang.getString("GUI.MobLoot.Per Stack Scaling");
        ItemStack scalingItem = new ItemStackBuilder()
                .setType(Material.REDSTONE)
                .setDisplayName(scalingName, new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(Lang.getString(entry.isPerStackScaling() ? "GUI.MobLoot.Editor.Enabled" : "GUI.MobLoot.Editor.Disabled"))))
                .build();
        slotCursor.add("per-stack-scaling", scalingItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            LootEditorAsync.edit(player, mobLootService, () -> entry.setPerStackScaling(!entry.isPerStackScaling()),
                    () -> navigation.openEntry(player, table, entry, context));
        });

        // Looting Chance Bonus
        ItemStack lootingChanceItem = new ItemStackBuilder()
                .setType(Material.SUNFLOWER)
                .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Looting Chance Bonus"), new MiniMessagePlaceholder("bonus", AdventureUtils.formatComponent("<secondary-color>" + (entry.getLootingChanceBonus() * 100))))
                .build();
        AdventureUtils.appendItemLore(lootingChanceItem, List.of(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Click To Set Looting Chance"))));
        slotCursor.add("looting-chance-bonus", lootingChanceItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Enter Looting Chance")), player);
            LootEditorInput.awaitInput(player, input -> {
                try {
                    double val = Double.parseDouble(input.replace("%", "").trim());
                    val = val / 100.0;
                    double bonus = val;
                    LootEditorAsync.edit(player, mobLootService, () -> entry.setLootingChanceBonus(bonus),
                            () -> navigation.openEntry(player, table, entry, context));
                } catch (Exception e) {
                    Lang.send(player, "General.Invalid Number");
                    navigation.openEntry(player, table, entry, context);
                }
            });
        });

        // Use Vanilla Looting toggle
        ItemStack vanillaLootingItem = new ItemStackBuilder()
                .setType(Material.ENCHANTED_BOOK)
                .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Use Vanilla Looting"), new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(Lang.getString(entry.isUseVanillaLooting() ? "GUI.MobLoot.Editor.Enabled" : "GUI.MobLoot.Editor.Disabled"))))
                .build();
        AdventureUtils.appendItemLore(vanillaLootingItem, List.of(
                AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Vanilla Looting Description"))
        ));
        slotCursor.add("use-vanilla-looting", vanillaLootingItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            LootEditorAsync.edit(player, mobLootService, () -> entry.setUseVanillaLooting(!entry.isUseVanillaLooting()),
                    () -> navigation.openEntry(player, table, entry, context));
        });

        // Looting Bonus Amount
        ItemStack lootingBonusItem = new ItemStackBuilder()
                .setType(Material.LAPIS_LAZULI)
                .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Looting Bonus Amount"),
                        new MiniMessagePlaceholder("min", AdventureUtils.formatComponent("<secondary-color>" + entry.getLootingMin())),
                        new MiniMessagePlaceholder("max", AdventureUtils.formatComponent("<secondary-color>" + entry.getLootingMax())))
                .build();
        AdventureUtils.appendItemLore(lootingBonusItem, List.of(
                AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Looting Bonus Description")),
                AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Click To Set Looting Bonus"))
        ));
        slotCursor.add("looting-bonus-amount", lootingBonusItem, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) {
                return;
            }
            event.setCancelled(true);
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Enter Looting Bonus")), player);
            LootEditorInput.awaitInput(player, input -> {
                if (input == null || input.equalsIgnoreCase("cancel")) {
                    navigation.openEntry(player, table, entry, context);
                    return;
                }
                try {
                    LootEntryGuiUtils.IntegerRange range = LootEntryGuiUtils.parseIntegerRange(input);
                    LootEditorAsync.edit(player, mobLootService, () -> {
                        entry.setLootingMin(range.min());
                        entry.setLootingMax(range.max());
                    }, () -> navigation.openEntry(player, table, entry, context));
                } catch (Exception e) {
                    Lang.send(player, "General.Invalid Number");
                    navigation.openEntry(player, table, entry, context);
                }
            });
        });

        slotCursor.savePosition(editorContext);
    }
}
