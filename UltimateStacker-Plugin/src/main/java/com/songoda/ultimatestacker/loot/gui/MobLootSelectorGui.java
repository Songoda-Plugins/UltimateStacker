package com.songoda.ultimatestacker.loot.gui;

import com.songoda.core.gui.Gui;
import com.songoda.core.gui.ItemStackBuilder;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import com.songoda.ultimatestacker.api.modules.loot.LootTable;
import com.songoda.ultimatestacker.config.LootTablesConfig;
import com.songoda.ultimatestacker.config.MobLootGuiConfig;
import net.kyori.adventure.text.Component;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@net.vortexdevelopment.vinject.annotation.component.Component
public class MobLootSelectorGui {
    @Inject
    private LootManager mobLootService;

    @Inject
    private MobLootGuiConfig guiConfig;

    public void open(Player player, int page, LootEditorNavigation navigation) {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            openLocked(player, page, navigation);
        }
    }

    private void openLocked(Player player, int page, LootEditorNavigation navigation) {
        MobLootGuiConfig.Menu settings = guiConfig.getSelector();
        Gui gui = new Gui(AdventureUtils.formatComponent(settings.getTitle()), Math.max(1, Math.min(6, settings.getRows())));

        // Add border
        gui.fillBorder(new ItemStack(MobLootGuiLayout.material(settings.getFiller(), Material.BLACK_STAINED_GLASS_PANE)));

        // Add mob type items
        Map<EntityType, LootTable> lootTables = mobLootService.getAllLootTables();

        List<EntityType> entityTypes = new ArrayList<>();
        for (EntityType type : EntityType.values()) {
            if (type.isAlive() && type.isSpawnable() && type != EntityType.ARMOR_STAND) {
                entityTypes.add(type);
            }
        }

        // Sort alphabetically by formatted name
        entityTypes.sort((a, b) -> LootEditorUtils.formatEntityTypeName(a).compareToIgnoreCase(LootEditorUtils.formatEntityTypeName(b)));

        int itemsPerPage = Math.max(1, settings.getItemsPerPage());
        int columns = Math.max(1, settings.getColumns());
        int itemStartX = MobLootGuiLayout.x(settings, "mob-entry", settings.getItemStartX());
        int itemStartY = MobLootGuiLayout.y(settings, "mob-entry", settings.getItemStartY());
        int maxPages = (int) Math.ceil((double) entityTypes.size() / itemsPerPage);
        int start = page * itemsPerPage;
        int end = Math.min(start + itemsPerPage, entityTypes.size());

        for (int i = start; i < end; i++) {
            EntityType entityType = entityTypes.get(i);
            int index = i - start;
            int x = (index % columns) + itemStartX;
            int y = (index / columns) + itemStartY;

            LootTable table = lootTables.get(entityType);
            int lootCount = table == null ? 0 : table.getEntries().size();

            String nameFormat = MobLootGuiLayout.name(settings, "mob-entry", Lang.getString("GUI.MobLoot.Selector.Entity Name"));
            List<MiniMessagePlaceholder> placeholders = Lang.createPlaceholders(
                    new MiniMessagePlaceholder("type", LootEditorUtils.formatEntityTypeName(entityType)),
                    new MiniMessagePlaceholder("count", lootCount)
            );

            List<Component> fallbackLore = new ArrayList<>();
            fallbackLore.add(AdventureUtils.formatComponent(
                    Lang.getString("GUI.MobLoot.Selector.Entry Count"),
                    placeholders
            ));
            fallbackLore.add(Component.empty());
            fallbackLore.add(AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Selector.Edit Loot")));
            List<Component> lore = MobLootGuiLayout.lore(settings, "mob-entry", fallbackLore,
                    placeholders.toArray(new MiniMessagePlaceholder[0]));

            ItemStack item = new ItemStackBuilder()
                    .setType(LootEditorUtils.getSpawnEggIcon(entityType))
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
                navigation.openTable(player, mobLootService.getLootTable(finalEntityType), LootEditorContext.forMobListPage(finalPage));
            }, x, y);
        }

        // Pagination buttons
        if (page > 0) {
            ItemStack prevButton = new ItemStackBuilder()
                    .setType(MobLootGuiLayout.material(settings, "previous-page", Material.ARROW))
                    .setDisplayName(MobLootGuiLayout.name(settings, "previous-page", Lang.getString("GUI.MobLoot.Selector.Previous Page")))
                    .build();
            MobLootGuiLayout.applyText(settings, "previous-page", prevButton);
            gui.addItem(prevButton, (event, gui1, guiItem) -> {
                event.setCancelled(true);
                navigation.openMainMenu(player, page - 1);
            }, MobLootGuiLayout.x(settings, "previous-page", 2), MobLootGuiLayout.y(settings, "previous-page", 5));
        }

        if (page < maxPages - 1) {
            ItemStack nextButton = new ItemStackBuilder()
                    .setType(MobLootGuiLayout.material(settings, "next-page", Material.ARROW))
                    .setDisplayName(MobLootGuiLayout.name(settings, "next-page", Lang.getString("GUI.MobLoot.Selector.Next Page")))
                    .build();
            MobLootGuiLayout.applyText(settings, "next-page", nextButton);
            gui.addItem(nextButton, (event, gui1, guiItem) -> {
                event.setCancelled(true);
                navigation.openMainMenu(player, page + 1);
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
            event.setCancelled(true);
            player.closeInventory();
        }, MobLootGuiLayout.x(settings, "back", 4), MobLootGuiLayout.y(settings, "back", 5));

        // Search instruction button
        ItemStack searchButton = new ItemStackBuilder()
                .setType(MobLootGuiLayout.material(settings, "search", Material.OAK_SIGN))
                .setDisplayName(MobLootGuiLayout.name(settings, "search", Lang.getString("GUI.MobLoot.Selector.Search Mob")))
                .build();

        List<Component> searchLore = MobLootGuiLayout.lore(settings, "search", List.of(
                        AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Selector.Search Command")),
                        AdventureUtils.formatComponent(Lang.getString("GUI.MobLoot.Selector.Search Description"))),
                new MiniMessagePlaceholder("type", "type"));

        AdventureUtils.formatItemLore(searchButton, searchLore);

        gui.addItem(searchButton, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            player.closeInventory();
            Lang.send(player, "General.Use Subcommand", new MiniMessagePlaceholder("cmd", "/ultimatestacker loot <type>"));
        }, MobLootGuiLayout.x(settings, "search", 8), MobLootGuiLayout.y(settings, "search", 5));

        gui.open(player);
        LootEditorSession.begin(player);
    }

}
