package net.vortexdevelopment.ultimatestacker.stack.entity;

import net.kyori.adventure.text.Component;
import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.core.compatibility.entity.CompatibleEntity;
import com.songoda.core.gui.Gui;
import com.songoda.core.gui.ItemStackBuilder;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import net.vortexdevelopment.ultimatestacker.api.modules.loot.LootManager;
import net.vortexdevelopment.ultimatestacker.config.MobConfig;
import net.vortexdevelopment.ultimatestacker.loot.DropCondition;
import net.vortexdevelopment.ultimatestacker.loot.LootEntry;
import net.vortexdevelopment.ultimatestacker.loot.LootTable;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.Bukkit;
import java.util.function.Consumer;
import java.util.UUID;
import java.util.HashMap;
import net.vortexdevelopment.ultimatestacker.UltimateStacker;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@net.vortexdevelopment.vinject.annotation.component.Component
public class MobLootEditorGui {

    @Inject
    private MobConfig mobConfig;

    @Inject
    private net.vortexdevelopment.ultimatestacker.config.MobsConfig mobsConfig;

    @Inject
    private LootManager mobLootService;

    public void openMainMenu(Player player) {
        openMainMenu(player, 0);
    }

    public void openMainMenu(Player player, int page) {
        String title = Lang.getString("GUI.MobLoot.Title");
        Gui gui = new Gui(title, 6);

        // Add border
        gui.fillBorder(new ItemStack(Material.BLACK_STAINED_GLASS_PANE));

        // Add mob type items
        @SuppressWarnings("unchecked")
        Map<EntityType, LootTable> lootTables = (Map<EntityType, LootTable>) (Map<?, ?>) mobLootService.getAllLootTables();
        
        List<EntityType> entityTypes = new ArrayList<>();
        for (EntityType type : EntityType.values()) {
            if (type.isAlive() && type.isSpawnable() && type != EntityType.ARMOR_STAND) {
                entityTypes.add(type);
            }
        }
        
        // Sort alphabetically by formatted name
        entityTypes.sort((a, b) -> formatEntityTypeName(a).compareToIgnoreCase(formatEntityTypeName(b)));

        int itemsPerPage = 28;
        int maxPages = (int) Math.ceil((double) entityTypes.size() / itemsPerPage);
        int start = page * itemsPerPage;
        int end = Math.min(start + itemsPerPage, entityTypes.size());

        for (int i = start; i < end; i++) {
            EntityType entityType = entityTypes.get(i);
            int index = i - start;
            int x = (index % 7) + 1;
            int y = (index / 7) + 1;

            LootTable table = lootTables.get(entityType);
            int lootCount = table != null ? table.getEntries().size() : 0;

            String nameFormat = "<gradient:#9200B7:#137FFF><type></gradient>";
            List<MiniMessagePlaceholder> placeholders = new ArrayList<>(Lang.staticPlaceholders);
            placeholders.add(new MiniMessagePlaceholder("type", formatEntityTypeName(entityType)));
            placeholders.add(new MiniMessagePlaceholder("count", String.valueOf(lootCount)));

            List<Component> lore = new ArrayList<>();
            lore.add(AdventureUtils.formatComponent(
                    "<primary-color>Loot Entries: <secondary-color><count>",
                    placeholders
            ));
            lore.add(Component.empty());
            lore.add(AdventureUtils.formatComponent("<primary-color>Click to edit loot"));

            ItemStack item = new ItemStackBuilder()
                    .setType(getSpawnEggIcon(entityType))
                    .setDisplayName(nameFormat, placeholders.toArray(new MiniMessagePlaceholder[0]))
                    .build();
            
            // Set lore manually using ItemMeta
            if (item.hasItemMeta() && item.getItemMeta() != null) {
                AdventureUtils.formatItemLore(item, lore);
            }

            EntityType finalEntityType = entityType;
            int finalPage = page;
            gui.addItem(item, (event, gui1, guiItem) -> {
                event.setCancelled(true);
                openLootListMenu(player, finalEntityType, 0, finalPage);
            }, x, y);
        }

        // Pagination buttons
        if (page > 0) {
            ItemStack prevButton = new ItemStackBuilder()
                    .setType(Material.ARROW)
                    .setDisplayName("<primary-color>Previous Page")
                    .build();
            gui.addItem(prevButton, (event, gui1, guiItem) -> {
                event.setCancelled(true);
                openMainMenu(player, page - 1);
            }, 2, 5);
        }

        if (page < maxPages - 1) {
            ItemStack nextButton = new ItemStackBuilder()
                    .setType(Material.ARROW)
                    .setDisplayName("<primary-color>Next Page")
                    .build();
            gui.addItem(nextButton, (event, gui1, guiItem) -> {
                event.setCancelled(true);
                openMainMenu(player, page + 1);
            }, 6, 5);
        }

        // Back button
        String backName = Lang.getString("GUI.Back Button Name");
        ItemStack backButton = new ItemStackBuilder()
                .setType(Material.BARRIER)
                .setDisplayName(backName)
                .build();

        gui.addItem(backButton, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            player.closeInventory();
        }, 4, 5);

        // Search instruction button
        ItemStack searchButton = new ItemStackBuilder()
                .setType(Material.OAK_SIGN)
                .setDisplayName("<primary-color>Search Mob")
                .build();
        
        List<Component> searchLore = new ArrayList<>();
        searchLore.add(AdventureUtils.formatComponent("<primary-color>Use <secondary-color>/ultimatestacker loot <type>"));
        searchLore.add(AdventureUtils.formatComponent("<primary-color>to directly jump to a mob's loot."));
        
        if (searchButton.hasItemMeta()) {
            AdventureUtils.formatItemLore(searchButton, searchLore);
        }

        gui.addItem(searchButton, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            player.closeInventory();
            Lang.send(player, "General.Use Subcommand", new MiniMessagePlaceholder("cmd", "/ultimatestacker loot <type>"));
        }, 8, 5);

        gui.open(player);
    }

    public void openLootListMenu(Player player, EntityType entityType, int page, int mainMenuPage) {
        LootTable table = (LootTable) mobLootService.getLootTable(entityType);
        openLootListMenu(player, table, page, mainMenuPage, null, null);
    }

    public void openLootListMenu(Player player, String tableId, int page, int mainMenuPage) {
        LootTable table = (LootTable) mobLootService.getLootTable(tableId);
        openLootListMenu(player, table, page, mainMenuPage, null, null);
    }

    public void openLootListMenu(Player player, LootTable table, int page, int mainMenuPage, LootTable parentTable, LootEntry parentEntry) {
        String title = Lang.getString("GUI.MobLoot.Edit Loot");
        if (table.getId() != null) {
             title += " (" + table.getId() + ")"; 
        }

        Gui gui = new Gui(title, 6);

        // Add border
        gui.fillBorder(new ItemStack(Material.BLACK_STAINED_GLASS_PANE));

        // Info Book (Top Center Border - y=0)
        ItemStack infoButton = new ItemStackBuilder()
                .setType(Material.BOOK)
                .setDisplayName("<primary-color>How to Add Loot")
                .build();
        
        List<Component> infoLore = new ArrayList<>();
        infoLore.add(AdventureUtils.formatComponent("<primary-color>Click any item in your inventory"));
        infoLore.add(AdventureUtils.formatComponent("<primary-color>to add it to this loot table."));
        infoLore.add(Component.empty());
        infoLore.add(AdventureUtils.formatComponent("<primary-color><secondary-color>Left-Click <primary-color>any entry to edit it."));
        infoLore.add(AdventureUtils.formatComponent("<primary-color><secondary-color>Right-Click <primary-color>any entry to delete it."));
        
        if (infoButton.hasItemMeta()) {
            AdventureUtils.formatItemLore(infoButton, infoLore);
        }
        gui.addItem(infoButton, (event, gui1, guiItem) -> event.setCancelled(true), 4, 0);

        // Exp Editor (Top Right Border - y=0)
        ItemStack expIcon = new ItemStackBuilder()
            .setType(Material.EXPERIENCE_BOTTLE)
            .setDisplayName("<primary-color>Set Experience")
            .setLore("")
            .build();
        
        List<Component> expLore = new ArrayList<>();
        if (table.getExpMin() != null && table.getExpMax() != null) {
            String expRange = table.getExpMin().equals(table.getExpMax()) ? 
                    String.valueOf(table.getExpMin()) : 
                    table.getExpMin() + " - " + table.getExpMax();
            expLore.add(AdventureUtils.formatComponent("<primary-color>Current: <secondary-color>" + expRange + " XP"));
        } else {
            expLore.add(AdventureUtils.formatComponent("<primary-color>Current: <secondary-color>Vanilla Default"));
        }
        expLore.add(Component.empty());
        expLore.addAll(AdventureUtils.formatComponent("<primary-color>Click to change experience drops", "<primary-color>Shift + Click to reset to Vanilla default"));
        
        AdventureUtils.appendItemLore(expIcon, expLore);
        
        gui.addItem(expIcon, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) return;
            event.setCancelled(true);

            // Check for shift click to reset
            if (event.isShiftClick()) {
                table.setExpMin(null);
                table.setExpMax(null);
                mobLootService.saveLootTables();
                openLootListMenu(player, table, page, mainMenuPage, parentTable, parentEntry);
                return;
            }

            player.closeInventory();
            
            Lang.send(player, "General.Plugin Prefix"); 
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter experience amount or range (e.g. 10 or 5-10):"), player);
            
            ChatInputHandler.awaitInput(player, (input) -> {
                if (input == null || input.equalsIgnoreCase("cancel")) {
                    openLootListMenu(player, table, page, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                try {
                    int min, max;
                    if (input.contains("-")) {
                        String[] parts = input.split("-");
                        min = Integer.parseInt(parts[0].trim());
                        max = Integer.parseInt(parts[1].trim());
                    } else {
                        min = Integer.parseInt(input.trim());
                        max = min;
                    }
                    table.setExpMin(min);
                    table.setExpMax(max);
                    mobLootService.saveLootTables();
                    openLootListMenu(player, table, page, mainMenuPage, parentTable, parentEntry);
                } catch (Exception e) {
                    Lang.send(player, "General.Invalid Number");
                    openLootListMenu(player, table, page, mainMenuPage, parentTable, parentEntry);
                }
            });
        }, 8, 0);

        // Edit Table Conditions / Parent Entry (Slot 6,0)
        if (parentEntry != null) {
            ItemStack conditionBtn = new ItemStackBuilder()
                    .setType(Material.WRITABLE_BOOK)
                    .setDisplayName("<primary-color>Edit Table Conditions / Settings")
                    .build();
            
            List<Component> condLore = new ArrayList<>();
            condLore.add(AdventureUtils.formatComponent("<primary-color>These conditions apply to the <secondary-color>entire table<primary-color>."));
            condLore.add(Component.empty());
            if (parentEntry.getConditions().isEmpty()) {
                condLore.add(AdventureUtils.formatComponent("<secondary-color>No conditions currently set."));
            } else {
                for (String cond : parentEntry.getConditions()) {
                    condLore.add(AdventureUtils.formatComponent("<secondary-color>- " + cond));
                }
            }
            condLore.add(Component.empty());
            condLore.add(AdventureUtils.formatComponent("<primary-color>Click to edit table-wide conditions."));
            
            AdventureUtils.formatItemLore(conditionBtn, condLore);
            
            gui.addItem(conditionBtn, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                event.setCancelled(true);
                openEditMenu(player, parentTable, parentEntry, page, mainMenuPage, null, null);
            }, 6, 0);
        }

        // Sub-Table Rolls (Top Left Border - y=0)
        // Only show for child tables (or sub-tables) that are being edited
        boolean hasRolls = table.getRollsMin() != null && table.getRollsMax() != null;
        Material rollsIcon = hasRolls ? Material.GOLD_INGOT : Material.IRON_INGOT;
        ItemStack rollsButton = new ItemStackBuilder()
                .setType(rollsIcon)
                .setDisplayName("<primary-color>Set Successful Rolls (Max Items)")
                .build();
        
        List<Component> rollsLore = new ArrayList<>();
        String currentRolls = "Unset (Roll All)";
        if (hasRolls) {
            currentRolls = table.getRollsMin().equals(table.getRollsMax()) ? 
                    String.valueOf(table.getRollsMin()) : 
                    table.getRollsMin() + " - " + table.getRollsMax();
        }
        rollsLore.add(AdventureUtils.formatComponent("<primary-color>Current: <secondary-color>" + currentRolls));
        rollsLore.add(Component.empty());
        rollsLore.add(AdventureUtils.formatComponent("<primary-color>Click to set max items to drop from this table"));
        rollsLore.add(AdventureUtils.formatComponent("<primary-color>Set to 0 or leave empty to roll each entry independently."));
        
        AdventureUtils.appendItemLore(rollsButton, rollsLore);
        
        gui.addItem(rollsButton, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) return;
            event.setCancelled(true);
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter max items to drop (e.g. 1 or 1-2):"), player);
            ChatInputHandler.awaitInput(player, (input) -> {
                if (input == null || input.equalsIgnoreCase("cancel")) {
                    openLootListMenu(player, table, page, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                try {
                    int min, max;
                    if (input.contains("-")) {
                        String[] parts = input.split("-");
                        min = Integer.parseInt(parts[0].trim());
                        max = Integer.parseInt(parts[1].trim());
                    } else {
                        min = Integer.parseInt(input.trim());
                        max = min;
                    }
                    if (min > max) { int temp = min; min = max; max = temp; }
                    
                    if (min <= 0) {
                        table.setRollsMin(null);
                        table.setRollsMax(null);
                    } else {
                        table.setRollsMin(min);
                        table.setRollsMax(max);
                    }
                    mobLootService.saveLootTables();
                    openLootListMenu(player, table, page, mainMenuPage, parentTable, parentEntry);
                } catch (Exception e) {
                    Lang.send(player, "General.Invalid Number");
                    openLootListMenu(player, table, page, mainMenuPage, parentTable, parentEntry);
                }
            });
        }, 0, 0);

        // Entity Custom Loot Toggle (Top Border - x=2, y=0)
        EntityType typeForToggle = getEffectiveEntityType(table, parentTable);
        if (typeForToggle != null) {
            net.vortexdevelopment.ultimatestacker.config.item.MobSetting setting = mobsConfig.getSettings(typeForToggle);
            if (setting != null) {
                boolean enabled = setting.isCustomLootEnabled();
                ItemStack toggleBtn = new ItemStackBuilder()
                        .setType(enabled ? Material.EMERALD_BLOCK : Material.REDSTONE_BLOCK)
                        .setDisplayName("<primary-color>Custom Loot Enabled: <enabled>", new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(enabled ? "<secondary-color>Yes" : "<red>No")))
                        .build();
                AdventureUtils.appendItemLore(toggleBtn, List.of(
                        AdventureUtils.formatComponent("<primary-color>Click to toggle custom loot for this entity")
                ));
                gui.addItem(toggleBtn, (event, gui1, guiItem) -> {
                    if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                    event.setCancelled(true);
                    setting.setCustomLootEnabled(!enabled);
                    mobLootService.saveLootTables();
                    net.vortexdevelopment.vinject.di.ConfigurationContainer.getInstance().saveConfig(net.vortexdevelopment.ultimatestacker.config.MobsConfig.class);
                    openLootListMenu(player, table, page, mainMenuPage, parentTable, parentEntry);
                }, 2, 0);
            }
        }

        // Add loot entries
        List<LootEntry> entries = table.getEntries();
        
        int itemsPerPage = 28;
        int maxPages = (int) Math.ceil((double) entries.size() / itemsPerPage);
        int start = page * itemsPerPage;
        int end = Math.min(start + itemsPerPage, entries.size());

        for (int i = start; i < end; i++) {
            LootEntry entry = entries.get(i);
            int index = i - start;
            int x = (index % 7) + 1;
            int y = (index / 7) + 1; // Content rows 1, 2, 3, 4

            ItemStack baseDisplayItem;
            List<Component> lore = new ArrayList<>();
            
            boolean isChild = entry.getChildLootId() != null || entry.getChildLoot() != null;
            if (isChild) {
                // Child Loot Display
                baseDisplayItem = new ItemStack(Material.CHEST);
                String childName = entry.getChildLootId() != null ? entry.getChildLootId() : (entry.getChildLoot() != null && entry.getChildLoot().getId() != null ? entry.getChildLoot().getId() : "Inlined Table");
                AdventureUtils.formatItemName(baseDisplayItem, AdventureUtils.formatComponent("<primary-color>Child Loot: <secondary-color>" + childName));
                
                lore.add(AdventureUtils.formatComponent("<secondary-color>Drop Chance: <white>" + (int)(entry.getDropChance() * 100) + "%"));
                lore.add(Component.empty());
                lore.add(AdventureUtils.formatComponent("<primary-color><secondary-color>Left-Click <primary-color>to open child loot"));
            } else {
                // Regular Item Display
                baseDisplayItem = entry.getItem();
                
                lore.add(AdventureUtils.formatComponent("<primary-color>Drop Chance: <secondary-color>" + (int)(entry.getDropChance() * 100) + "%"));
                lore.add(Component.empty());
                lore.add(AdventureUtils.formatComponent("<primary-color><secondary-color>Left-Click <primary-color>to edit"));
            }
            lore.add(AdventureUtils.formatComponent("<primary-color><secondary-color>Right-Click <primary-color>to delete"));
            
            // Keep the GUI display item separate from the actual loot item data.
            ItemStack displayItem = baseDisplayItem.clone();
            List<Component> combinedLore = new ArrayList<>();
            if (displayItem.getItemMeta() != null) {
                List<Component> existingLore = displayItem.getItemMeta().lore();
                if (existingLore != null && !existingLore.isEmpty()) {
                    combinedLore.addAll(existingLore);
                    combinedLore.add(Component.empty());
                }
            }
            combinedLore.addAll(lore);
            AdventureUtils.formatItemLore(displayItem, combinedLore);
            
            gui.addItem(displayItem, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                event.setCancelled(true);
                if (event.isRightClick()) {
                    table.removeEntry(entry);
                    mobLootService.saveLootTables();
                    openLootListMenu(player, table, page, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                
                if (entry.getChildLootId() != null || entry.getChildLoot() != null) {
                    // Open Child Loot
                    LootTable childTable = entry.getChildLoot();
                    if (childTable == null) {
                        childTable = (LootTable) mobLootService.getLootTable(entry.getChildLootId());
                    }
                    openLootListMenu(player, childTable, 0, mainMenuPage, table, entry);
                } else {
                    openEditMenu(player, table, entry, page, mainMenuPage, parentTable, parentEntry);
                }
            }, x, y);
        }

        // Add inventory click handler for adding items
        gui.setOnBottomClick((InventoryClickEvent event) -> {
            event.setCancelled(true);
            ItemStack clickedItem = event.getCurrentItem();
            if (clickedItem != null && clickedItem.getType() != Material.AIR) {
                LootEntry newEntry = new LootEntry();
                newEntry.setItem(clickedItem.clone());
                newEntry.setChance(0.1);
                newEntry.setMinAmount(1);
                newEntry.setMaxAmount(clickedItem.getAmount());

                table.addEntry(newEntry);
                mobLootService.saveLootTables();
                openLootListMenu(player, table, page, mainMenuPage, parentTable, parentEntry);
            }
        });

        // Create Child Loot Button (Bottom Right)
        ItemStack childLootBtn = new ItemStackBuilder()
                .setType(Material.ENDER_CHEST)
                .setDisplayName("<primary-color>Create Child Loot Table")
                .build();
        gui.addItem(childLootBtn, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter ID for new child loot table:"), player);
            ChatInputHandler.awaitInput(player, (id) -> {
                if (id == null || id.equalsIgnoreCase("cancel")) {
                    openLootListMenu(player, table, page, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                if (id.isEmpty()) return;
                
                mobLootService.getLootTable(id); // Ensure creation
                
                LootEntry childEntry = new LootEntry();
                childEntry.setChildLootId(id);
                childEntry.setChance(1.0); 
                
                table.addEntry(childEntry);
                mobLootService.saveLootTables();
                openLootListMenu(player, table, page, mainMenuPage, parentTable, parentEntry);
            });
        }, 8, 5);

        // Pagination buttons
        if (page > 0) {
            ItemStack prevButton = new ItemStackBuilder()
                    .setType(Material.ARROW)
                    .setDisplayName("<primary-color>Previous Page")
                    .build();
            gui.addItem(prevButton, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                event.setCancelled(true);
                openLootListMenu(player, table, page - 1, mainMenuPage, parentTable, parentEntry);
            }, 2, 5);
        }

        if (page < maxPages - 1) {
            ItemStack nextButton = new ItemStackBuilder()
                    .setType(Material.ARROW)
                    .setDisplayName("<primary-color>Next Page")
                    .build();
            gui.addItem(nextButton, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                event.setCancelled(true);
                openLootListMenu(player, table, page + 1, mainMenuPage, parentTable, parentEntry);
            }, 6, 5);
        }

        // Back button
        String backName = Lang.getString("GUI.Back Button Name");
        ItemStack backButton = new ItemStackBuilder()
                .setType(Material.BARRIER)
                .setDisplayName(backName)
                .build();

        gui.addItem(backButton, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) return;
            event.setCancelled(true);
            if (parentTable != null) {
                openLootListMenu(player, parentTable, 0, mainMenuPage, null, null);
            } else {
                openMainMenu(player, mainMenuPage);
            }
        }, 4, 5);

        gui.open(player);
    }

    public void openEditMenu(Player player, LootTable table, LootEntry entry, int lootListPage, int mainMenuPage, LootTable parentTable, LootEntry parentEntry) {
        String title = Lang.getString("GUI.MobLoot.Edit Loot");

        Gui gui = new Gui(title, 6);

        // Add border
        gui.fillBorder(new ItemStack(Material.BLACK_STAINED_GLASS_PANE));

        // Drop chance
        String dropChanceName = Lang.getString("GUI.MobLoot.Drop Chance");
        ItemStack dropChanceItem = new ItemStackBuilder()
                .setType(Material.EXPERIENCE_BOTTLE)
                .setDisplayName(dropChanceName, new MiniMessagePlaceholder("chance", AdventureUtils.formatComponent("<secondary-color>" + (entry.getDropChance() * 100))))
                .build();
        
        AdventureUtils.appendItemLore(dropChanceItem, List.of(AdventureUtils.formatComponent("<primary-color>Click to set chance via chat")));
        
        EntityType type = getEffectiveEntityType(table, parentTable);
        int currentX = 1;
        int currentY = 1;

        gui.addItem(dropChanceItem, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) return;
            event.setCancelled(true);
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter drop chance (0-100)%:"), player);
            ChatInputHandler.awaitInput(player, input -> {
                if (input == null || input.equalsIgnoreCase("cancel")) {
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                try {
                    double val = Double.parseDouble(input.replace("%", "").trim());
                    val = val / 100.0;
                    val = Math.max(0.0, Math.min(1.0, val));
                    entry.setChance(val);
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                } catch (NumberFormatException e) {
                    Lang.send(player, "General.Invalid Number");
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                }
            });
        }, currentX++, currentY);

        if (currentX > 7) { currentX = 1; currentY++; }

        // Require player damage toggle
        boolean requireDamage = entry.hasCondition(DropCondition.REQUIRE_PLAYER_DAMAGE);
        String damageName = Lang.getString("GUI.MobLoot.Require Player Damage");
        ItemStack damageItem = new ItemStackBuilder()
                .setType(Material.IRON_SWORD)
                .setDisplayName(damageName, new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(requireDamage ? "<secondary-color>Yes" : "<red>No")))
                .build();
        gui.addItem(damageItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            if (requireDamage) {
                entry.removeCondition(DropCondition.REQUIRE_PLAYER_DAMAGE);
            } else {
                entry.addCondition(DropCondition.REQUIRE_PLAYER_DAMAGE);
            }
            mobLootService.saveLootTables();
            openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Require player kill toggle
        boolean requireKill = entry.hasCondition(DropCondition.REQUIRE_PLAYER_KILL);
        String killName = Lang.getString("GUI.MobLoot.Require Player Kill");
        ItemStack killItem = new ItemStackBuilder()
                .setType(Material.DIAMOND_SWORD)
                .setDisplayName(killName, new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(requireKill ? "<secondary-color>Yes" : "<red>No")))
                .build();
        gui.addItem(killItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            if (requireKill) {
                entry.removeCondition(DropCondition.REQUIRE_PLAYER_KILL);
            } else {
                entry.addCondition(DropCondition.REQUIRE_PLAYER_KILL);
            }
            mobLootService.saveLootTables();
            openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Require looting toggle
        boolean requireLooting = entry.hasCondition(DropCondition.REQUIRE_LOOTING);
        ItemStack lootingToggleItem = new ItemStackBuilder()
                .setType(Material.GOLDEN_SWORD)
                .setDisplayName("<primary-color>Require Looting: <enabled>", new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(requireLooting ? "<secondary-color>Yes" : "<red>No")))
                .build();
        gui.addItem(lootingToggleItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            if (requireLooting) {
                entry.removeCondition(DropCondition.REQUIRE_LOOTING);
            } else {
                entry.addCondition(DropCondition.REQUIRE_LOOTING);
            }
            mobLootService.saveLootTables();
            openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Adult only toggle
        boolean isAdultOnly = entry.hasCondition(DropCondition.IS_ADULT);
        ItemStack adultOnlyItem = new ItemStackBuilder()
                .setType(Material.WHEAT)
                .setDisplayName("<primary-color>Adult Only: <enabled>", new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(isAdultOnly ? "<secondary-color>Yes" : "<red>No")))
                .build();
        gui.addItem(adultOnlyItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            if (isAdultOnly) {
                entry.removeCondition(DropCondition.IS_ADULT);
            } else {
                entry.addCondition(DropCondition.IS_ADULT);
                entry.removeCondition(DropCondition.IS_BABY);
            }
            mobLootService.saveLootTables();
            openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Baby only toggle
        boolean isBabyOnly = entry.hasCondition(DropCondition.IS_BABY);
        ItemStack babyOnlyItem = new ItemStackBuilder()
                .setType(Material.EGG)
                .setDisplayName("<primary-color>Baby Only: <enabled>", new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(isBabyOnly ? "<secondary-color>Yes" : "<red>No")))
                .build();
        gui.addItem(babyOnlyItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            if (isBabyOnly) {
                entry.removeCondition(DropCondition.IS_BABY);
            } else {
                entry.addCondition(DropCondition.IS_BABY);
                entry.removeCondition(DropCondition.IS_ADULT);
            }
            mobLootService.saveLootTables();
            openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Min stack size
        String minStackName = Lang.getString("GUI.MobLoot.Min Stack Size");
        ItemStack minStackItem = new ItemStackBuilder()
                .setType(Material.STONE)
                .setDisplayName(minStackName, new MiniMessagePlaceholder("size", AdventureUtils.formatComponent("<secondary-color>" + entry.getMinStackSize())))
                .build();
        gui.addItem(minStackItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            int current = entry.getMinStackSize();
            if (event.isLeftClick()) {
                entry.setMinStackSize(current + 1);
            } else if (event.isRightClick()) {
                entry.setMinStackSize(Math.max(1, current - 1));
            }
            mobLootService.saveLootTables();
            openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Min/Max Amount editing
        ItemStack amountItem = new ItemStackBuilder()
                .setType(Material.CHEST)
                .setDisplayName("<primary-color>Min / Max Amount: <secondary-color><min> - <max>", 
                        new MiniMessagePlaceholder("min", AdventureUtils.formatComponent("<secondary-color>" + entry.getMinAmount())),
                        new MiniMessagePlaceholder("max", AdventureUtils.formatComponent("<secondary-color>" + entry.getMaxAmount())))
                .build();
        
        AdventureUtils.appendItemLore(amountItem, List.of(AdventureUtils.formatComponent("<primary-color>Click to set amount or range via chat")));

        gui.addItem(amountItem, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) return;
            event.setCancelled(true);
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter amount (e.g. 5) or range (e.g. 1-10):"), player);
            ChatInputHandler.awaitInput(player, input -> {
                if (input == null || input.equalsIgnoreCase("cancel")) {
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                try {
                    int min, max;
                    if (input.contains("-")) {
                        String[] parts = input.split("-");
                        min = Integer.parseInt(parts[0].trim());
                        max = Integer.parseInt(parts[1].trim());
                    } else {
                        min = Integer.parseInt(input.trim());
                        max = min;
                    }
                    if (min > max) { int temp = min; min = max; max = temp; }
                    entry.setMinAmount(min);
                    entry.setMaxAmount(max);
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                } catch (Exception e) {
                    Lang.send(player, "General.Invalid Number");
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                }
            });
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Per stack scaling toggle
        String scalingName = Lang.getString("GUI.MobLoot.Per Stack Scaling");
        ItemStack scalingItem = new ItemStackBuilder()
                .setType(Material.REDSTONE)
                .setDisplayName(scalingName, new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(entry.isPerStackScaling() ? "<secondary-color>Yes" : "<red>No")))
                .build();
        gui.addItem(scalingItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            entry.setPerStackScaling(!entry.isPerStackScaling());
            mobLootService.saveLootTables();
            openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Looting Chance Bonus
        ItemStack lootingChanceItem = new ItemStackBuilder()
                .setType(Material.SUNFLOWER)
                .setDisplayName("<primary-color>Looting Chance Bonus: <secondary-color><bonus>%", new MiniMessagePlaceholder("bonus", AdventureUtils.formatComponent("<secondary-color>" + (entry.getLootingChanceBonus() * 100))))
                .build();
        AdventureUtils.appendItemLore(lootingChanceItem, List.of(AdventureUtils.formatComponent("<primary-color>Click to set bonus chance per level")));
        gui.addItem(lootingChanceItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter looting bonus chance (e.g. 1.5)%:"), player);
            ChatInputHandler.awaitInput(player, input -> {
                try {
                    double val = Double.parseDouble(input.replace("%", "").trim());
                    val = val / 100.0;
                    entry.setLootingChanceBonus(val);
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                } catch (Exception e) {
                    Lang.send(player, "General.Invalid Number");
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                }
            });
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Use Vanilla Looting toggle
        ItemStack vanillaLootingItem = new ItemStackBuilder()
                .setType(Material.ENCHANTED_BOOK)
                .setDisplayName("<primary-color>Use Vanilla Looting: <enabled>", new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(entry.isUseVanillaLooting() ? "<secondary-color>Yes" : "<red>No")))
                .build();
        AdventureUtils.appendItemLore(vanillaLootingItem, List.of(
                AdventureUtils.formatComponent("<primary-color>If enabled, adds <secondary-color>1 to max drop per level of Looting.")
        ));
        gui.addItem(vanillaLootingItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            entry.setUseVanillaLooting(!entry.isUseVanillaLooting());
            mobLootService.saveLootTables();
            openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Looting Bonus Amount
        ItemStack lootingBonusItem = new ItemStackBuilder()
                .setType(Material.LAPIS_LAZULI)
                .setDisplayName("<primary-color>Looting Bonus Amount: <secondary-color><min> - <max>",
                        new MiniMessagePlaceholder("min", AdventureUtils.formatComponent("<secondary-color>" + entry.getLootingMin())),
                        new MiniMessagePlaceholder("max", AdventureUtils.formatComponent("<secondary-color>" + entry.getLootingMax())))
                .build();
        AdventureUtils.appendItemLore(lootingBonusItem, List.of(
                AdventureUtils.formatComponent("<primary-color>Fixed bonus added if any level of Looting is present."),
                AdventureUtils.formatComponent("<primary-color>Click to set bonus amount or range (e.g. 0-1)")
        ));
        gui.addItem(lootingBonusItem, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) return;
            event.setCancelled(true);
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter looting bonus amount (e.g. 1) or range (e.g. 0-1):"), player);
            ChatInputHandler.awaitInput(player, input -> {
                if (input == null || input.equalsIgnoreCase("cancel")) {
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                try {
                    int min, max;
                    if (input.contains("-")) {
                        String[] parts = input.split("-");
                        min = Integer.parseInt(parts[0].trim());
                        max = Integer.parseInt(parts[1].trim());
                    } else {
                        min = Integer.parseInt(input.trim());
                        max = min;
                    }
                    if (min > max) { int temp = min; min = max; max = temp; }
                    entry.setLootingMin(min);
                    entry.setLootingMax(max);
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                } catch (Exception e) {
                    Lang.send(player, "General.Invalid Number");
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                }
            });
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Specialized Kill Conditions Toggle
        
        // Skeleton shot toggle
        if (DropCondition.SKELETON_SHOT.isRelevant(type, entry.getConditions())) {
            boolean skeletonShot = entry.hasCondition(DropCondition.SKELETON_SHOT);
            ItemStack skeletonToggleItem = new ItemStackBuilder()
                    .setType(Material.SKELETON_SKULL)
                    .setDisplayName("<primary-color>Killed by Skeleton: <enabled>", new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(skeletonShot ? "<secondary-color>Yes" : "<red>No")))
                    .build();
            gui.addItem(skeletonToggleItem, (event, gui1, guiItem) -> {
                event.setCancelled(true);
                if (skeletonShot) {
                    entry.removeCondition(DropCondition.SKELETON_SHOT);
                } else {
                    entry.addCondition(DropCondition.SKELETON_SHOT);
                }
                mobLootService.saveLootTables();
                openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // Charged creeper toggle
        if (DropCondition.CHARGED_CREEPER.isRelevant(type, entry.getConditions())) {
            boolean chargedCreeper = entry.hasCondition(DropCondition.CHARGED_CREEPER);
            ItemStack creeperToggleItem = new ItemStackBuilder()
                    .setType(Material.CREEPER_HEAD)
                    .setDisplayName("<primary-color>Killed by Charged Creeper: <enabled>", new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(chargedCreeper ? "<secondary-color>Yes" : "<red>No")))
                    .build();
            gui.addItem(creeperToggleItem, (event, gui1, guiItem) -> {
                event.setCancelled(true);
                if (chargedCreeper) {
                    entry.removeCondition(DropCondition.CHARGED_CREEPER);
                } else {
                    entry.addCondition(DropCondition.CHARGED_CREEPER);
                }
                mobLootService.saveLootTables();
                openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // On fire toggle
        boolean onFire = entry.hasCondition(DropCondition.ON_FIRE);
        ItemStack fireToggleItem = new ItemStackBuilder()
                .setType(Material.FLINT_AND_STEEL)
                .setDisplayName("<primary-color>Must be On Fire: <enabled>", new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(onFire ? "<secondary-color>Yes" : "<red>No")))
                .build();
        gui.addItem(fireToggleItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            if (onFire) {
                entry.removeCondition(DropCondition.ON_FIRE);
            } else {
                entry.addCondition(DropCondition.ON_FIRE);
            }
            mobLootService.saveLootTables();
            openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Fire aspect toggle
        boolean fireAspect = entry.hasCondition(DropCondition.KILLED_BY_FIRE_ASPECT);
        ItemStack fireAspectToggleItem = new ItemStackBuilder()
                .setType(Material.BLAZE_POWDER)
                .setDisplayName("<primary-color>Killed by Fire Aspect: <enabled>", new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(fireAspect ? "<secondary-color>Yes" : "<red>No")))
                .build();
        gui.addItem(fireAspectToggleItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            if (fireAspect) {
                entry.removeCondition(DropCondition.KILLED_BY_FIRE_ASPECT);
            } else {
                entry.addCondition(DropCondition.KILLED_BY_FIRE_ASPECT);
            }
            mobLootService.saveLootTables();
            openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Killed by frog toggle
        if (CompatibleEntity.FROG.isSupported() && DropCondition.KILLED_BY_FROG.isRelevant(type, entry.getConditions())) {
            boolean killedByFrog = entry.hasCondition(DropCondition.KILLED_BY_FROG);
            ItemStack frogToggleItem = new ItemStackBuilder()
                    .setType(Material.getMaterial("FROG_SPAWN_EGG"))
                    .setDisplayName("<primary-color>Killed by Frog: <enabled>", new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(killedByFrog ? "<secondary-color>Yes" : "<red>No")))
                    .build();
            gui.addItem(frogToggleItem, (event, gui1, guiItem) -> {
                event.setCancelled(true);
                if (killedByFrog) {
                    entry.removeCondition(DropCondition.KILLED_BY_FROG);
                } else {
                    entry.addCondition(DropCondition.KILLED_BY_FROG);
                }
                mobLootService.saveLootTables();
                openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }

            // Frog Variant Toggles
            addFrogVariantToggle(gui, player, table, entry, DropCondition.FROG_WARM, Material.getMaterial("OCHRE_FROGLIGHT"), currentX++, currentY, lootListPage, mainMenuPage, parentTable, parentEntry);
            if (currentX > 7) { currentX = 1; currentY++; }
            addFrogVariantToggle(gui, player, table, entry, DropCondition.FROG_COLD, Material.getMaterial("VERDANT_FROGLIGHT"), currentX++, currentY, lootListPage, mainMenuPage, parentTable, parentEntry);
            if (currentX > 7) { currentX = 1; currentY++; }
            addFrogVariantToggle(gui, player, table, entry, DropCondition.FROG_TEMPERATE, Material.getMaterial("PEARLESCENT_FROGLIGHT"), currentX++, currentY, lootListPage, mainMenuPage, parentTable, parentEntry);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // Raid captain toggle
        if (DropCondition.RAID_CAPTAIN.isRelevant(type, entry.getConditions())) {
            boolean raidCaptain = entry.hasCondition(DropCondition.RAID_CAPTAIN);
            ItemStack captainToggleItem = new ItemStackBuilder()
                    .setType(Material.WHITE_BANNER)
                    .setDisplayName("<primary-color>Raid Captain Only: <enabled>", new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(raidCaptain ? "<secondary-color>Yes" : "<red>No")))
                    .build();
            gui.addItem(captainToggleItem, (event, gui1, guiItem) -> {
                event.setCancelled(true);
                if (raidCaptain) {
                    entry.removeCondition(DropCondition.RAID_CAPTAIN);
                } else {
                    entry.addCondition(DropCondition.RAID_CAPTAIN);
                }
                mobLootService.saveLootTables();
                openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        if (currentX > 7) { currentX = 1; currentY++; }

        // Spawn reason check
        String currentReason = entry.getConditions().stream()
                .filter(c -> c.startsWith("SPAWN_REASON:"))
                .map(c -> c.substring(13))
                .findFirst().orElse("NONE");

        ItemStack spawnReasonItem = new ItemStackBuilder()
                .setType(Material.SPAWNER)
                .setDisplayName("<primary-color>Spawn Reason: <secondary-color><reason>", new MiniMessagePlaceholder("reason", AdventureUtils.formatComponent("<secondary-color>" + currentReason)))
                .build();
        AdventureUtils.appendItemLore(spawnReasonItem, List.of(
                AdventureUtils.formatComponent("<primary-color>Click to set required spawn reason (e.g. NATURAL)"),
                AdventureUtils.formatComponent("<primary-color>Right-Click to clear condition")
        ));
        gui.addItem(spawnReasonItem, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            if (event.isRightClick()) {
                entry.getConditions().removeIf(c -> c.startsWith("SPAWN_REASON:"));
                mobLootService.saveLootTables();
                openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                return;
            }
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter required Spawn Reason (e.g. NATURAL, SPAWNER, EGG):"), player);
            ChatInputHandler.awaitInput(player, input -> {
                if (input == null || input.equalsIgnoreCase("cancel")) {
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                entry.getConditions().removeIf(c -> c.startsWith("SPAWN_REASON:"));
                entry.addCondition("SPAWN_REASON:" + input.trim().toUpperCase());
                mobLootService.saveLootTables();
                openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
            });
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Sheep Color check
        if (DropCondition.SHEEP_COLOR.isRelevant(type, entry.getConditions())) {
            String currentColor = entry.getConditions().stream()
                    .filter(c -> c.startsWith("SHEEP_COLOR:"))
                    .map(c -> c.substring(12))
                    .findFirst().orElse("NONE");

            ItemStack sheepColorItem = new ItemStackBuilder()
                    .setType(Material.WHITE_WOOL)
                    .setDisplayName("<primary-color>Sheep Color: <secondary-color><color>", new MiniMessagePlaceholder("color", AdventureUtils.formatComponent("<secondary-color>" + currentColor)))
                    .build();
            AdventureUtils.appendItemLore(sheepColorItem, List.of(
                    AdventureUtils.formatComponent("<primary-color>Click to set required sheep color (e.g. RED)"),
                    AdventureUtils.formatComponent("<primary-color>Right-Click to clear condition")
            ));
            gui.addItem(sheepColorItem, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                event.setCancelled(true);
                if (event.isRightClick()) {
                    entry.getConditions().removeIf(c -> c.startsWith("SHEEP_COLOR:"));
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                player.closeInventory();
                AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter required Sheep Color (e.g. WHITE, RED, BLUE):"), player);
                ChatInputHandler.awaitInput(player, input -> {
                    if (input == null || input.equalsIgnoreCase("cancel")) {
                        openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                        return;
                    }
                    entry.getConditions().removeIf(c -> c.startsWith("SHEEP_COLOR:"));
                    entry.addCondition("SHEEP_COLOR:" + input.trim().toUpperCase());
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                });
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // Frog Variant check
        if (CompatibleEntity.FROG.isSupported() && DropCondition.FROG_VARIANT.isRelevant(type, entry.getConditions())) {
            String currentFrog = entry.getConditions().stream()
                    .filter(c -> c.startsWith("FROG_VARIANT:"))
                    .map(c -> c.substring(13))
                    .findFirst().orElse("NONE");

            ItemStack frogVariantItem = new ItemStackBuilder()
                    .setType(Material.getMaterial("FROG_SPAWN_EGG"))
                    .setDisplayName("<primary-color>Frog Variant: <secondary-color><variant>", new MiniMessagePlaceholder("variant", AdventureUtils.formatComponent("<secondary-color>" + currentFrog)))
                    .build();
            AdventureUtils.appendItemLore(frogVariantItem, List.of(
                    AdventureUtils.formatComponent("<primary-color>Click to set required frog variant (e.g. WARM, COLD, TEMPERATE)"),
                    AdventureUtils.formatComponent("<primary-color>Right-Click to clear condition")
            ));
            gui.addItem(frogVariantItem, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                event.setCancelled(true);
                if (event.isRightClick()) {
                    entry.getConditions().removeIf(c -> c.startsWith("FROG_VARIANT:"));
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                player.closeInventory();
                AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter required Frog Variant (e.g. WARM, COLD, TEMPERATE):"), player);
                ChatInputHandler.awaitInput(player, input -> {
                    if (input == null || input.equalsIgnoreCase("cancel")) {
                        openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                        return;
                    }
                    entry.getConditions().removeIf(c -> c.startsWith("FROG_VARIANT:"));
                    entry.addCondition("FROG_VARIANT:" + input.trim().toUpperCase());
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                });
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // Axolotl Variant check
        if (DropCondition.AXOLOTL_VARIANT.isRelevant(type, entry.getConditions())) {
            String currentAxo = entry.getConditions().stream()
                    .filter(c -> c.startsWith("AXOLOTL_VARIANT:"))
                    .map(c -> c.substring(16))
                    .findFirst().orElse("NONE");

            ItemStack axoVariantItem = new ItemStackBuilder()
                    .setType(Material.AXOLOTL_SPAWN_EGG)
                    .setDisplayName("<primary-color>Axolotl Variant: <secondary-color><variant>", new MiniMessagePlaceholder("variant", AdventureUtils.formatComponent("<secondary-color>" + currentAxo)))
                    .build();
            AdventureUtils.appendItemLore(axoVariantItem, List.of(
                    AdventureUtils.formatComponent("<primary-color>Click to set required axolotl variant (e.g. BLUE)"),
                    AdventureUtils.formatComponent("<primary-color>Right-Click to clear condition")
            ));
            gui.addItem(axoVariantItem, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                event.setCancelled(true);
                if (event.isRightClick()) {
                    entry.getConditions().removeIf(c -> c.startsWith("AXOLOTL_VARIANT:"));
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                player.closeInventory();
                AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter required Axolotl Variant (e.g. LUCY, WILD, GOLD, CYAN, BLUE):"), player);
                ChatInputHandler.awaitInput(player, input -> {
                    if (input == null || input.equalsIgnoreCase("cancel")) {
                        openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                        return;
                    }
                    entry.getConditions().removeIf(c -> c.startsWith("AXOLOTL_VARIANT:"));
                    entry.addCondition("AXOLOTL_VARIANT:" + input.trim().toUpperCase());
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                });
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // Cat Type check
        if (DropCondition.CAT_TYPE.isRelevant(type, entry.getConditions())) {
            String currentCat = entry.getConditions().stream()
                    .filter(c -> c.startsWith("CAT_TYPE:"))
                    .map(c -> c.substring(9))
                    .findFirst().orElse("NONE");

            ItemStack catTypeItem = new ItemStackBuilder()
                    .setType(Material.CAT_SPAWN_EGG)
                    .setDisplayName("<primary-color>Cat Type: <secondary-color><type>", new MiniMessagePlaceholder("type", AdventureUtils.formatComponent("<secondary-color>" + currentCat)))
                    .build();
            AdventureUtils.appendItemLore(catTypeItem, List.of(
                    AdventureUtils.formatComponent("<primary-color>Click to set required cat type (e.g. ALL_BLACK)"),
                    AdventureUtils.formatComponent("<primary-color>Right-Click to clear condition")
            ));
            gui.addItem(catTypeItem, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                event.setCancelled(true);
                if (event.isRightClick()) {
                    entry.getConditions().removeIf(c -> c.startsWith("CAT_TYPE:"));
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                player.closeInventory();
                AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter required Cat Type (e.g. ALL_BLACK, TABBY, CALICO):"), player);
                ChatInputHandler.awaitInput(player, input -> {
                    if (input == null || input.equalsIgnoreCase("cancel")) {
                        openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                        return;
                    }
                    entry.getConditions().removeIf(c -> c.startsWith("CAT_TYPE:"));
                    entry.addCondition("CAT_TYPE:" + input.trim().toUpperCase());
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                });
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // Villager Type check
        if (DropCondition.VILLAGER_TYPE.isRelevant(type, entry.getConditions())) {
            String currentVilType = entry.getConditions().stream()
                    .filter(c -> c.startsWith("VILLAGER_TYPE:"))
                    .map(c -> c.substring(14))
                    .findFirst().orElse("NONE");

            ItemStack vilTypeItem = new ItemStackBuilder()
                    .setType(Material.VILLAGER_SPAWN_EGG)
                    .setDisplayName("<primary-color>Villager Type: <secondary-color><type>", new MiniMessagePlaceholder("type", AdventureUtils.formatComponent("<secondary-color>" + currentVilType)))
                    .build();
            AdventureUtils.appendItemLore(vilTypeItem, List.of(
                    AdventureUtils.formatComponent("<primary-color>Click to set required villager type (e.g. PLAINS)"),
                    AdventureUtils.formatComponent("<primary-color>Right-Click to clear condition")
            ));
            gui.addItem(vilTypeItem, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                event.setCancelled(true);
                if (event.isRightClick()) {
                    entry.getConditions().removeIf(c -> c.startsWith("VILLAGER_TYPE:"));
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                player.closeInventory();
                AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter required Villager Type (e.g. PLAINS, DESERT, SAVANNA):"), player);
                ChatInputHandler.awaitInput(player, input -> {
                    if (input == null || input.equalsIgnoreCase("cancel")) {
                        openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                        return;
                    }
                    entry.getConditions().removeIf(c -> c.startsWith("VILLAGER_TYPE:"));
                    entry.addCondition("VILLAGER_TYPE:" + input.trim().toUpperCase());
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                });
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // Villager Profession check
        if (DropCondition.VILLAGER_PROFESSION.isRelevant(type, entry.getConditions())) {
            String currentVilProf = entry.getConditions().stream()
                    .filter(c -> c.startsWith("VILLAGER_PROFESSION:"))
                    .map(c -> c.substring(20))
                    .findFirst().orElse("NONE");

            ItemStack vilProfItem = new ItemStackBuilder()
                    .setType(Material.EMERALD)
                    .setDisplayName("<primary-color>Villager Profession: <secondary-color><prof>", new MiniMessagePlaceholder("prof", AdventureUtils.formatComponent("<secondary-color>" + currentVilProf)))
                    .build();
            AdventureUtils.appendItemLore(vilProfItem, List.of(
                    AdventureUtils.formatComponent("<primary-color>Click to set required villager profession (e.g. FARMER)"),
                    AdventureUtils.formatComponent("<primary-color>Right-Click to clear condition")
            ));
            gui.addItem(vilProfItem, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                event.setCancelled(true);
                if (event.isRightClick()) {
                    entry.getConditions().removeIf(c -> c.startsWith("VILLAGER_PROFESSION:"));
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                player.closeInventory();
                AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter required Villager Profession (e.g. FARMER, LIBRARIAN, CLERIC):"), player);
                ChatInputHandler.awaitInput(player, input -> {
                    if (input == null || input.equalsIgnoreCase("cancel")) {
                        openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                        return;
                    }
                    entry.getConditions().removeIf(c -> c.startsWith("VILLAGER_PROFESSION:"));
                    entry.addCondition("VILLAGER_PROFESSION:" + input.trim().toUpperCase());
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                });
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // Zombified toggle
        if (DropCondition.ZOMBIEFIED.isRelevant(type, entry.getConditions())) {
            boolean zombified = entry.hasCondition(DropCondition.ZOMBIEFIED);
            ItemStack zombifiedToggleItem = new ItemStackBuilder()
                    .setType(Material.ZOMBIE_VILLAGER_SPAWN_EGG)
                    .setDisplayName("<primary-color>Must be Zombified: <enabled>", new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(zombified ? "<secondary-color>Yes" : "<red>No")))
                    .build();
            gui.addItem(zombifiedToggleItem, (event, gui1, guiItem) -> {
                event.setCancelled(true);
                if (zombified) {
                    entry.removeCondition(DropCondition.ZOMBIEFIED);
                } else {
                    entry.addCondition(DropCondition.ZOMBIEFIED);
                }
                mobLootService.saveLootTables();
                openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // Mooshroom Variant check
        if (DropCondition.MOOSHROOM_VARIANT.isRelevant(type, entry.getConditions())) {
            String currentMoosh = entry.getConditions().stream()
                    .filter(c -> c.startsWith("MOOSHROOM_VARIANT:"))
                    .map(c -> c.substring(18))
                    .findFirst().orElse("NONE");

            ItemStack mooshVariantItem = new ItemStackBuilder()
                    .setType(Material.MOOSHROOM_SPAWN_EGG)
                    .setDisplayName("<primary-color>Mooshroom Variant: <secondary-color><variant>", new MiniMessagePlaceholder("variant", AdventureUtils.formatComponent("<secondary-color>" + currentMoosh)))
                    .build();
            AdventureUtils.appendItemLore(mooshVariantItem, List.of(
                    AdventureUtils.formatComponent("<primary-color>Click to set required mooshroom variant (e.g. RED, BROWN)"),
                    AdventureUtils.formatComponent("<primary-color>Right-Click to clear condition")
            ));
            gui.addItem(mooshVariantItem, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                event.setCancelled(true);
                if (event.isRightClick()) {
                    entry.getConditions().removeIf(c -> c.startsWith("MOOSHROOM_VARIANT:"));
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                player.closeInventory();
                AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter required Mooshroom Variant (e.g. RED, BROWN):"), player);
                ChatInputHandler.awaitInput(player, input -> {
                    if (input == null || input.equalsIgnoreCase("cancel")) {
                        openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                        return;
                    }
                    entry.getConditions().removeIf(c -> c.startsWith("MOOSHROOM_VARIANT:"));
                    entry.addCondition("MOOSHROOM_VARIANT:" + input.trim().toUpperCase());
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                });
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // Parrot Variant check
        if (DropCondition.PARROT_VARIANT.isRelevant(type, entry.getConditions())) {
            String currentParrot = entry.getConditions().stream()
                    .filter(c -> c.startsWith("PARROT_VARIANT:"))
                    .map(c -> c.substring(15))
                    .findFirst().orElse("NONE");

            ItemStack parrotVariantItem = new ItemStackBuilder()
                    .setType(Material.PARROT_SPAWN_EGG)
                    .setDisplayName("<primary-color>Parrot Variant: <secondary-color><variant>", new MiniMessagePlaceholder("variant", AdventureUtils.formatComponent("<secondary-color>" + currentParrot)))
                    .build();
            AdventureUtils.appendItemLore(parrotVariantItem, List.of(
                    AdventureUtils.formatComponent("<primary-color>Click to set required parrot variant (e.g. RED)"),
                    AdventureUtils.formatComponent("<primary-color>Right-Click to clear condition")
            ));
            gui.addItem(parrotVariantItem, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                event.setCancelled(true);
                if (event.isRightClick()) {
                    entry.getConditions().removeIf(c -> c.startsWith("PARROT_VARIANT:"));
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                player.closeInventory();
                AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter required Parrot Variant (e.g. RED, BLUE, GREEN, CYAN, GRAY):"), player);
                ChatInputHandler.awaitInput(player, input -> {
                    if (input == null || input.equalsIgnoreCase("cancel")) {
                        openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                        return;
                    }
                    entry.getConditions().removeIf(c -> c.startsWith("PARROT_VARIANT:"));
                    entry.addCondition("PARROT_VARIANT:" + input.trim().toUpperCase());
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                });
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // Panda Variant check
        if (DropCondition.PANDA_VARIANT.isRelevant(type, entry.getConditions())) {
            String currentPanda = entry.getConditions().stream()
                    .filter(c -> c.startsWith("PANDA_VARIANT:"))
                    .map(c -> c.substring(14))
                    .findFirst().orElse("NONE");

            ItemStack pandaVariantItem = new ItemStackBuilder()
                    .setType(Material.PANDA_SPAWN_EGG)
                    .setDisplayName("<primary-color>Panda Variant: <secondary-color><variant>", new MiniMessagePlaceholder("variant", AdventureUtils.formatComponent("<secondary-color>" + currentPanda)))
                    .build();
            AdventureUtils.appendItemLore(pandaVariantItem, List.of(
                    AdventureUtils.formatComponent("<primary-color>Click to set required panda variant (e.g. BROWN)"),
                    AdventureUtils.formatComponent("<primary-color>Right-Click to clear condition")
            ));
            gui.addItem(pandaVariantItem, (event, gui1, guiItem) -> {
                if (event.getClickedInventory() != event.getView().getTopInventory()) return;
                event.setCancelled(true);
                if (event.isRightClick()) {
                    entry.getConditions().removeIf(c -> c.startsWith("PANDA_VARIANT:"));
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                player.closeInventory();
                AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter required Panda Variant (e.g. NORMAL, BROWN, LAZY, WORRIED, PLAYFUL, AGGRESSIVE, WEAK):"), player);
                ChatInputHandler.awaitInput(player, input -> {
                    if (input == null || input.equalsIgnoreCase("cancel")) {
                        openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                        return;
                    }
                    entry.getConditions().removeIf(c -> c.startsWith("PANDA_VARIANT:"));
                    entry.addCondition("PANDA_VARIANT:" + input.trim().toUpperCase());
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                });
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // Looting Min/Max Amount Range
        ItemStack lootingAmountItem = new ItemStackBuilder()
                .setType(Material.GLOWSTONE_DUST)
                .setDisplayName("<primary-color>Looting Amount Range: <secondary-color><min> - <max>", 
                        new MiniMessagePlaceholder("min", AdventureUtils.formatComponent("<secondary-color>" + entry.getLootingMin())),
                        new MiniMessagePlaceholder("max", AdventureUtils.formatComponent("<secondary-color>" + entry.getLootingMax())))
                .build();
        AdventureUtils.appendItemLore(lootingAmountItem, List.of(AdventureUtils.formatComponent("<primary-color>Click to set looting amount range per level")));
        gui.addItem(lootingAmountItem, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) return;
            event.setCancelled(true);
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter looting amount range (e.g. 0-1):"), player);
            ChatInputHandler.awaitInput(player, input -> {
                if (input == null || input.equalsIgnoreCase("cancel")) {
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                try {
                    int min, max;
                    if (input.contains("-")) {
                        String[] parts = input.split("-");
                        min = Integer.parseInt(parts[0].trim());
                        max = Integer.parseInt(parts[1].trim());
                    } else {
                        min = Integer.parseInt(input.trim());
                        max = min;
                    }
                    if (min > max) { int temp = min; min = max; max = temp; }
                    entry.setLootingMin(min);
                    entry.setLootingMax(max);
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                } catch (Exception e) {
                    Lang.send(player, "General.Invalid Number");
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                }
            });
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Vehicle check
        String currentVehicle = entry.getConditions().stream()
                .filter(c -> c.startsWith(DropCondition.VEHICLE.name() + ":"))
                .map(c -> {
                    String[] parts = c.split(":");
                    return parts.length > 1 ? parts[1] : "NONE";
                })
                .findFirst().orElse("NONE");

        ItemStack vehicleItem = new ItemStackBuilder()
                .setType(Material.SADDLE)
                .setDisplayName("<primary-color>Required Vehicle: <secondary-color><vehicle>", new MiniMessagePlaceholder("vehicle", AdventureUtils.formatComponent("<secondary-color>" + currentVehicle)))
                .build();
        AdventureUtils.appendItemLore(vehicleItem, List.of(
                AdventureUtils.formatComponent("<primary-color>Click to set required vehicle (e.g. CHICKEN)"),
                AdventureUtils.formatComponent("<primary-color>Right-Click to clear condition")
        ));
        gui.addItem(vehicleItem, (event, gui1, guiItem) -> {
            if (event.getClickedInventory() != event.getView().getTopInventory()) return;
            event.setCancelled(true);
            if (event.isRightClick()) {
                entry.getConditions().removeIf(c -> c.startsWith(DropCondition.VEHICLE.name() + ":"));
                mobLootService.saveLootTables();
                openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                return;
            }
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter required Vehicle Type (e.g. CHICKEN, HORSE, STRIDER):"), player);
            ChatInputHandler.awaitInput(player, input -> {
                if (input == null || input.equalsIgnoreCase("cancel")) {
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                entry.getConditions().removeIf(c -> c.startsWith(DropCondition.VEHICLE.name() + ":"));
                entry.addCondition(DropCondition.VEHICLE.name() + ":" + input.trim().toUpperCase());
                mobLootService.saveLootTables();
                openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
            });
        }, currentX++, currentY);
        if (currentX > 7) { currentX = 1; currentY++; }

        // Child Loot Amount Range
        if (entry.getChildLootId() != null || entry.getChildLoot() != null) {
            ItemStack childAmountItem = new ItemStackBuilder()
                    .setType(Material.CHEST)
                    .setDisplayName("<primary-color>Child Loot Amount Range: <secondary-color><min> - <max>", 
                            new MiniMessagePlaceholder("min", AdventureUtils.formatComponent("<secondary-color>" + entry.getMinChildDrops())),
                            new MiniMessagePlaceholder("max", AdventureUtils.formatComponent("<secondary-color>" + entry.getMaxChildDrops())))
                    .build();
            AdventureUtils.appendItemLore(childAmountItem, List.of(AdventureUtils.formatComponent("<primary-color>Click to set how many items to roll from child loot")));
            gui.addItem(childAmountItem, (event, gui1, guiItem) -> {
                event.setCancelled(true);
                player.closeInventory();
                AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter child loot roll range (e.g. 1-2):"), player);
                ChatInputHandler.awaitInput(player, input -> {
                    try {
                        int min, max;
                        if (input.contains("-")) {
                            String[] parts = input.split("-");
                            min = Integer.parseInt(parts[0].trim());
                            max = Integer.parseInt(parts[1].trim());
                        } else {
                            min = Integer.parseInt(input.trim());
                            max = min;
                        }
                        if (min > max) { int temp = min; min = max; max = temp; }
                        entry.setMinChildDrops(min);
                        entry.setMaxChildDrops(max);
                        mobLootService.saveLootTables();
                        openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    } catch (Exception e) {
                        Lang.send(player, "General.Invalid Number");
                        openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    }
                });
            }, currentX++, currentY);
            if (currentX > 7) { currentX = 1; currentY++; }
        }

        // PDC Condition Manager (Bottom Left Border - x=0, y=4)
        List<String> pdcConditions = entry.getConditions() != null ? 
                entry.getConditions().stream().filter(c -> c.startsWith("PDC:")).toList() : List.of();
        
        ItemStack pdcIcon = new ItemStackBuilder()
                .setType(Material.NAME_TAG)
                .setDisplayName("<primary-color>PDC Conditions")
                .build();
        
        List<Component> pdcLore = new ArrayList<>();
        if (pdcConditions.isEmpty()) {
            pdcLore.add(AdventureUtils.formatComponent("<secondary-color>None set."));
        } else {
            for (String cond : pdcConditions) {
                String display = cond.substring(4); // Remove PDC:
                pdcLore.add(AdventureUtils.formatComponent("<secondary-color>- <secondary-color>" + display));
            }
        }
        pdcLore.add(Component.empty());
        pdcLore.add(AdventureUtils.formatComponent("<primary-color>Left-Click to add a PDC condition"));
        pdcLore.add(AdventureUtils.formatComponent("<primary-color>Right-Click to clear PDC conditions"));
        
        AdventureUtils.appendItemLore(pdcIcon, pdcLore);
        
        gui.addItem(pdcIcon, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            if (event.isRightClick()) {
                if (entry.getConditions() != null) {
                    entry.getConditions().removeIf(c -> c.startsWith("PDC:"));
                    mobLootService.saveLootTables();
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                }
                return;
            }
            
            player.closeInventory();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Enter PDC condition in format: <white>namespace:key:value"), player);
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<secondary-color>Example: <white>mynamespace:score:10"), player);
            
            ChatInputHandler.awaitInput(player, input -> {
                if (!input.contains(":")) {
                    AdventureUtils.sendMessage(AdventureUtils.formatComponent("<red>Invalid format. Use namespace:key:value"), player);
                    openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
                    return;
                }
                
                String fullCond = "PDC:" + input.trim();
                entry.addCondition(fullCond);
                mobLootService.saveLootTables();
                openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
            });
        }, 8, 5);

        // Back button
        String backName = Lang.getString("GUI.Back Button Name");
        ItemStack backButton = new ItemStackBuilder()
                .setType(Material.ARROW)
                .setDisplayName(backName)
                .build();

        gui.addItem(backButton, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            openLootListMenu(player, table, lootListPage, mainMenuPage, parentTable, parentEntry);
        }, 0, 5);

        gui.open(player);
    }

    private EntityType getEffectiveEntityType(LootTable table, LootTable parentTable) {
        if (table != null) {
            EntityType type = table.getEntityTypeEnum();
            if (type != null) return type;
        }
        if (parentTable != null) {
            return getEffectiveEntityType(parentTable, null);
        }
        return null;
    }

    private String formatEntityTypeName(EntityType entityType) {
        String name = entityType.name().toLowerCase().replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder formatted = new StringBuilder();

        for (String word : words) {
            if (!formatted.isEmpty()) {
                formatted.append(" ");
            }
            formatted.append(word.substring(0, 1).toUpperCase())
                    .append(word.substring(1));
        }

        return formatted.toString();
    }
    private Material getSpawnEggIcon(EntityType type) {
        String name = type.name();
        Material material = Material.getMaterial(name + "_SPAWN_EGG");
        
        if (material == null) {
             // Try some special cases or fallback
             switch (name) {
                 case "MUSHROOM_COW": // Mooshroom
                     material = Material.MOOSHROOM_SPAWN_EGG;
                     break;
                 case "SNOWMAN": // Snow Golem
                     material = Material.PUMPKIN;
                     break;
                 case "IRON_GOLEM":
                     material = Material.IRON_BLOCK;
                     break;
                 default:
                     material = Material.SPAWNER;
                     break;
             }
        }
        
        // Final fallback

        
        return material;
    }
    private void addFrogVariantToggle(Gui gui, Player player, LootTable table, LootEntry entry, DropCondition condition, Material icon, int x, int y, int lootListPage, int mainMenuPage, LootTable parentTable, LootEntry parentEntry) {
        boolean enabled = entry.hasCondition(condition);
        ItemStack item = new ItemStackBuilder()
                .setType(icon)
                .setDisplayName("<primary-color>" + condition.getDescription() + ": <enabled>", new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(enabled ? "<secondary-color>Yes" : "<red>No")))
                .build();
        gui.addItem(item, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            if (enabled) {
                entry.removeCondition(condition);
            } else {
                entry.addCondition(condition);
            }
            mobLootService.saveLootTables();
            openEditMenu(player, table, entry, lootListPage, mainMenuPage, parentTable, parentEntry);
        }, x, y);
    }

    public static class ChatInputHandler implements Listener {
        private final Player player;
        private final Consumer<String> callback;
        private static final Map<UUID, ChatInputHandler> activeHandlers = new HashMap<>();

        public ChatInputHandler(Player player, Consumer<String> callback) {
            this.player = player;
            this.callback = callback;
        }

        public static void awaitInput(Player player, Consumer<String> callback) {
            if (activeHandlers.containsKey(player.getUniqueId())) {
                HandlerList.unregisterAll(activeHandlers.get(player.getUniqueId()));
            }
            ChatInputHandler handler = new ChatInputHandler(player, callback);
            activeHandlers.put(player.getUniqueId(), handler);
            Bukkit.getPluginManager().registerEvents(handler, UltimateStacker.getInstance());
        }

        @EventHandler(priority = EventPriority.LOWEST)
        public void onChat(AsyncPlayerChatEvent event) {
            if (event.getPlayer().getUniqueId().equals(player.getUniqueId())) {
                event.setCancelled(true);
                final String input = event.getMessage().trim();
                
                HandlerList.unregisterAll(this);
                activeHandlers.remove(player.getUniqueId());
                
                Bukkit.getScheduler().runTask(UltimateStacker.getInstance(), () -> callback.accept(input));
            }
        }
    }
}
