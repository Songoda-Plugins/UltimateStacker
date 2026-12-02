package com.songoda.ultimatestacker.loot.gui;

import com.songoda.core.gui.Gui;
import com.songoda.core.gui.ItemStackBuilder;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import com.songoda.ultimatestacker.api.modules.loot.LootTable;
import com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry;
import com.songoda.ultimatestacker.config.LootTablesConfig;
import com.songoda.ultimatestacker.config.MobLootGuiConfig;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryEditorContext;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryEditorElements;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@Component
public class LootEntryEditorGui {

    @Inject
    private LootManager mobLootService;

    @Inject
    private LootEntryEditorElements editorElements;

    @Inject
    private MobLootGuiConfig guiConfig;

    public void open(Player player, LootTable table, LootEntry entry, LootEditorContext context, LootEditorNavigation navigation) {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            openLocked(player, table, entry, context, navigation);
        }
    }

    private void openLocked(Player player, LootTable table, LootEntry entry, LootEditorContext context, LootEditorNavigation navigation) {
        LootTable parentTable = context.parentTable();
        MobLootGuiConfig.Menu settings = guiConfig.getEntryEditor();
        Gui gui = new Gui(AdventureUtils.formatComponent(settings.getTitle()),
                Math.max(1, Math.min(6, settings.getRows())));
        gui.fillBorder(new ItemStack(MobLootGuiLayout.material(settings.getFiller(), Material.BLACK_STAINED_GLASS_PANE)));

        EntityType entityType = LootEditorUtils.getEffectiveEntityType(table, parentTable);
        LootEntryEditorContext editorContext = new LootEntryEditorContext(player, gui, table, entry, context,
                navigation, entityType, mobLootService, settings);
        editorElements.render(editorContext);

        ItemStack backButton = new ItemStackBuilder()
                .setType(MobLootGuiLayout.material(settings, "back", Material.ARROW))
                .setDisplayName(MobLootGuiLayout.name(settings, "back", Lang.getString("GUI.Back Button Name")))
                .build();
        MobLootGuiLayout.applyText(settings, "back", backButton);
        gui.addItem(backButton, (event, gui1, guiItem) -> {
            event.setCancelled(true);
            navigation.openTable(player, table, context);
        }, MobLootGuiLayout.x(settings, "back", 0), MobLootGuiLayout.y(settings, "back", 5));

        gui.open(player);
        LootEditorSession.begin(player);
    }
}
