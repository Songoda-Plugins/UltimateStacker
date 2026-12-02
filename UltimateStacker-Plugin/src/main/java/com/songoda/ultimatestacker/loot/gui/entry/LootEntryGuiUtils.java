package com.songoda.ultimatestacker.loot.gui.entry;

import com.songoda.core.gui.ClickConsumer;
import com.songoda.core.gui.Gui;
import com.songoda.core.gui.GuiHolder;
import com.songoda.core.gui.GuiItem;
import com.songoda.core.gui.ItemStackBuilder;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry;
import com.songoda.ultimatestacker.config.MobLootGuiConfig;
import com.songoda.ultimatestacker.loot.DropCondition;
import com.songoda.ultimatestacker.loot.gui.LootEditorAsync;
import com.songoda.ultimatestacker.loot.gui.LootEditorInput;
import com.songoda.ultimatestacker.loot.gui.MobLootGuiLayout;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

public final class LootEntryGuiUtils {

    private LootEntryGuiUtils() {
    }

    public static void addValueConditions(LootEntryEditorContext editorContext, SlotCursor slotCursor,
                                          List<ValueCondition> conditions) {
        for (ValueCondition condition : conditions) {
            if (condition.isRelevant().test(editorContext)) {
                addValueCondition(editorContext, slotCursor, condition);
            }
        }
    }

    public static void addConditionToggles(LootEntryEditorContext editorContext, SlotCursor slotCursor,
                                           List<ConditionToggle> toggles) {
        for (ConditionToggle toggle : toggles) {
            if (!toggle.isRelevant().test(editorContext)) {
                continue;
            }

            boolean enabled = editorContext.getEntry().hasCondition(toggle.condition().name());
            ItemStack item = new ItemStackBuilder()
                    .setType(configuredMaterial(editorContext, toggle.id(), toggle.material()))
                    .setDisplayName(toggle.displayName(), new MiniMessagePlaceholder("enabled",
                            AdventureUtils.formatComponent(Lang.getString(enabled ? "GUI.MobLoot.Editor.Enabled" : "GUI.MobLoot.Editor.Disabled"))))
                    .build();
            slotCursor.addToggle(toggle.id(), editorContext, toggle.condition(), item);
        }
    }

    public static void addIntegerRangeInput(LootEntryEditorContext editorContext, SlotCursor slotCursor, String itemId,
                                            ItemStack item, String inputPrompt, BiConsumer<Integer, Integer> onRangeEntered) {
        slotCursor.add(itemId, item, (event, gui, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) {
                return;
            }
            event.setCancelled(true);
            Player player = editorContext.getPlayer();
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent(inputPrompt), player);
            LootEditorInput.awaitInput(player, input -> {
                if (input == null || input.equalsIgnoreCase("cancel")) {
                    reopen(editorContext);
                    return;
                }

                try {
                    IntegerRange range = parseIntegerRange(input);
                    LootEditorAsync.edit(player, editorContext.getLootManager(),
                            () -> onRangeEntered.accept(range.min(), range.max()), () -> reopen(editorContext));
                } catch (NumberFormatException exception) {
                    Lang.send(player, "General.Invalid Number");
                    reopen(editorContext);
                }
            });
        });
    }

    private static void addValueCondition(LootEntryEditorContext editorContext, SlotCursor slotCursor,
                                          ValueCondition condition) {
        LootEntry entry = editorContext.getEntry();
        String currentValue = getConditionValue(entry, condition.conditionPrefix());
        ItemStack item = new ItemStackBuilder()
                .setType(configuredMaterial(editorContext, condition.id(), condition.material()))
                .setDisplayName(condition.displayName(), new MiniMessagePlaceholder(condition.placeholder(),
                        AdventureUtils.formatComponent("<secondary-color>" + currentValue)))
                .build();
        AdventureUtils.appendItemLore(item, List.of(
                AdventureUtils.formatComponent(condition.clickPrompt()),
                AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Editor.Clear Condition"))));

        slotCursor.add(condition.id(), item, (event, gui, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) {
                return;
            }
            event.setCancelled(true);
            if (event.isRightClick()) {
                LootEditorAsync.edit(editorContext.getPlayer(), editorContext.getLootManager(),
                        () -> clearCondition(entry, condition.conditionPrefix()), () -> reopen(editorContext));
                return;
            }

            Player player = editorContext.getPlayer();
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent(condition.inputPrompt()), player);
            LootEditorInput.awaitInput(player, input -> {
                if (input == null || input.equalsIgnoreCase("cancel")) {
                    editorContext.getNavigation().openEntry(player, editorContext.getTable(), entry,
                            editorContext.getNavigationContext());
                    return;
                }

                LootEditorAsync.edit(player, editorContext.getLootManager(), () -> {
                    clearCondition(entry, condition.conditionPrefix());
                    entry.addCondition(condition.conditionPrefix() + input.trim().toUpperCase(Locale.ROOT));
                }, () -> reopen(editorContext));
            });
        });
    }

    private static String getConditionValue(LootEntry entry, String conditionPrefix) {
        return entry.getConditions().stream()
                .filter(condition -> condition.startsWith(conditionPrefix))
                .map(condition -> condition.substring(conditionPrefix.length()))
                .findFirst()
                .orElse(Lang.getString("GUI.MobLoot.Editor.None"));
    }

    private static void clearCondition(LootEntry entry, String conditionPrefix) {
        entry.getConditions().removeIf(condition -> condition.startsWith(conditionPrefix));
    }

    private static void reopen(LootEntryEditorContext editorContext) {
        editorContext.getNavigation().openEntry(editorContext.getPlayer(), editorContext.getTable(),
                editorContext.getEntry(), editorContext.getNavigationContext());
    }

    private static Material configuredMaterial(LootEntryEditorContext context, String itemId, Material fallback) {
        MobLootGuiConfig.Item item = context.getLayout().item(itemId);
        if (item == null || item.getMaterial() == null || item.getMaterial().isBlank()) {
            return fallback;
        }
        Material configured = Material.matchMaterial(item.getMaterial());
        return configured == null ? fallback : configured;
    }

    public static IntegerRange parseIntegerRange(String input) {
        String[] parts = input.split("-", -1);
        if (parts.length > 2) {
            throw new NumberFormatException("Expected a single value or a range");
        }

        int min = Integer.parseInt(parts[0].trim());
        int max = parts.length == 2 ? Integer.parseInt(parts[1].trim()) : min;
        return min <= max ? new IntegerRange(min, max) : new IntegerRange(max, min);
    }

    public record IntegerRange(int min, int max) {
    }

    public record ValueCondition(String id, Predicate<LootEntryEditorContext> isRelevant, String conditionPrefix,
                                 Material material, String displayName, String placeholder, String clickPrompt,
                                 String inputPrompt) {
    }

    public record ConditionToggle(String id, Predicate<LootEntryEditorContext> isRelevant, DropCondition condition,
                                  Material material, String displayName) {
    }

    public static final class SlotCursor {

        private final LootEntryEditorContext editorContext;
        private final Gui gui;
        private int x;
        private int y;

        public SlotCursor(LootEntryEditorContext editorContext) {
            this.editorContext = editorContext;
            this.gui = editorContext.getGui();
            this.x = editorContext.getSlotX();
            this.y = editorContext.getSlotY();
        }

        public void add(String itemId, ItemStack item, ClickConsumer<InventoryClickEvent, GuiHolder, GuiItem> clickHandler) {
            MobLootGuiConfig.Item settings = editorContext.getLayout().item(itemId);
            applyMaterial(item, settings);
            MobLootGuiLayout.applyText(editorContext.getLayout(), itemId, item, placeholders(itemId));
            int itemX = settings == null ? x : settings.getX();
            int itemY = settings == null ? y : settings.getY();
            gui.addItem(item, clickHandler, itemX, itemY);
            advance();
        }

        public void addToggle(String itemId, LootEntryEditorContext editorContext, DropCondition condition, ItemStack item) {
            MobLootGuiConfig.Item settings = editorContext.getLayout().item(itemId);
            MobLootGuiLayout.applyText(editorContext.getLayout(), itemId, item, placeholders(itemId));
            int itemX = settings == null ? x : settings.getX();
            int itemY = settings == null ? y : settings.getY();
            editorContext.toggleCondition(itemId, condition, item, itemX, itemY);
            advance();
        }

        public void savePosition(LootEntryEditorContext editorContext) {
            editorContext.setSlot(x, y);
        }

        private void advance() {
            x++;
            if (x > 7) {
                x = 1;
                y++;
            }
        }

        private void applyMaterial(ItemStack item, MobLootGuiConfig.Item settings) {
            if (settings == null || settings.getMaterial() == null || settings.getMaterial().isBlank()) {
                return;
            }
            Material configured = Material.matchMaterial(settings.getMaterial());
            if (configured == null) {
                return;
            }
            item.setType(configured);
        }

        private MiniMessagePlaceholder[] placeholders(String itemId) {
            LootEntry entry = editorContext.getEntry();
            String enabledKey = switch (itemId) {
                case "require-player-damage" -> DropCondition.REQUIRE_PLAYER_DAMAGE.name();
                case "require-player-kill" -> DropCondition.REQUIRE_PLAYER_KILL.name();
                case "require-looting" -> DropCondition.REQUIRE_LOOTING.name();
                case "adult-only" -> DropCondition.IS_ADULT.name();
                case "baby-only" -> DropCondition.IS_BABY.name();
                case "zombified" -> DropCondition.ZOMBIEFIED.name();
                case "killed-by-skeleton" -> DropCondition.SKELETON_SHOT.name();
                case "killed-by-charged-creeper" -> DropCondition.CHARGED_CREEPER.name();
                case "must-be-on-fire" -> DropCondition.ON_FIRE.name();
                case "killed-by-fire-aspect" -> DropCondition.KILLED_BY_FIRE_ASPECT.name();
                case "killed-by-frog" -> DropCondition.KILLED_BY_FROG.name();
                case "killed-by-warm-frog" -> DropCondition.FROG_WARM.name();
                case "killed-by-cold-frog" -> DropCondition.FROG_COLD.name();
                case "killed-by-temperate-frog" -> DropCondition.FROG_TEMPERATE.name();
                case "raid-captain-only" -> DropCondition.RAID_CAPTAIN.name();
                default -> null;
            };
            List<MiniMessagePlaceholder> values = new java.util.ArrayList<>();
            if (enabledKey != null) {
                boolean enabled = entry.hasCondition(enabledKey);
                values.add(new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(
                        Lang.getString(enabled ? "GUI.MobLoot.Editor.Enabled" : "GUI.MobLoot.Editor.Disabled"))));
            }
            values.add(new MiniMessagePlaceholder("chance", String.valueOf(entry.getDropChance() * 100)));
            values.add(new MiniMessagePlaceholder("size", String.valueOf(entry.getMinStackSize())));
            values.add(new MiniMessagePlaceholder("min", String.valueOf(entry.getMinAmount())));
            values.add(new MiniMessagePlaceholder("max", String.valueOf(entry.getMaxAmount())));
            values.add(new MiniMessagePlaceholder("bonus", String.valueOf(entry.getLootingChanceBonus() * 100)));
            values.add(new MiniMessagePlaceholder("looting-min", String.valueOf(entry.getLootingMin())));
            values.add(new MiniMessagePlaceholder("looting-max", String.valueOf(entry.getLootingMax())));
            values.add(new MiniMessagePlaceholder("child-min", String.valueOf(entry.getMinChildDrops())));
            values.add(new MiniMessagePlaceholder("child-max", String.valueOf(entry.getMaxChildDrops())));
            values.add(new MiniMessagePlaceholder("reason", conditionValue(entry, "SPAWN_REASON:")));
            values.add(new MiniMessagePlaceholder("color", conditionValue(entry, "SHEEP_COLOR:")));
            values.add(new MiniMessagePlaceholder("variant", firstConditionValue(entry, "FROG_VARIANT:", "AXOLOTL_VARIANT:", "MOOSHROOM_VARIANT:", "PARROT_VARIANT:", "PANDA_VARIANT:")));
            values.add(new MiniMessagePlaceholder("type", firstConditionValue(entry, "CAT_TYPE:", "VILLAGER_TYPE:")));
            values.add(new MiniMessagePlaceholder("prof", conditionValue(entry, "VILLAGER_PROFESSION:")));
            values.add(new MiniMessagePlaceholder("vehicle", conditionValue(entry, DropCondition.VEHICLE.name() + ":")));
            if (itemId.equals("pdc-conditions")) {
                List<String> pdcConditions = entry.getConditions().stream()
                        .filter(condition -> condition.startsWith("PDC:"))
                        .map(condition -> "<secondary-color>- " + condition.substring(4))
                        .toList();
                values.add(new MiniMessagePlaceholder("conditions", AdventureUtils.formatComponent(
                        pdcConditions.isEmpty() ? Lang.getString("GUI.MobLoot.Editor.None") : String.join("<newline>", pdcConditions))));
            }
            if (itemId.equals("per-stack-scaling") || itemId.equals("use-vanilla-looting")) {
                boolean enabled = itemId.equals("per-stack-scaling") ? entry.isPerStackScaling() : entry.isUseVanillaLooting();
                values.add(new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(Lang.getString(
                        enabled ? "GUI.MobLoot.Editor.Enabled" : "GUI.MobLoot.Editor.Disabled"))));
            }
            return values.toArray(new MiniMessagePlaceholder[0]);
        }

        private String conditionValue(LootEntry entry, String prefix) {
            return entry.getConditions().stream()
                    .filter(condition -> condition.startsWith(prefix))
                    .map(condition -> condition.substring(prefix.length()))
                    .findFirst()
                    .orElse(Lang.getString("GUI.MobLoot.Editor.None"));
        }

        private String firstConditionValue(LootEntry entry, String... prefixes) {
            for (String prefix : prefixes) {
                String value = conditionValue(entry, prefix);
                if (!value.equals(Lang.getString("GUI.MobLoot.Editor.None"))) {
                    return value;
                }
            }
            return Lang.getString("GUI.MobLoot.Editor.None");
        }
    }
}
