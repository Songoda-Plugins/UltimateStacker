package com.songoda.ultimatestacker.loot.gui;

import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.ultimatestacker.config.MobLootGuiConfig;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class MobLootGuiLayout {

    private MobLootGuiLayout() {
    }

    static int x(MobLootGuiConfig.Menu menu, String itemId, int fallback) {
        MobLootGuiConfig.Item item = menu.item(itemId);
        return item == null ? fallback : item.getX();
    }

    static int y(MobLootGuiConfig.Menu menu, String itemId, int fallback) {
        MobLootGuiConfig.Item item = menu.item(itemId);
        return item == null ? fallback : item.getY();
    }

    public static Material material(MobLootGuiConfig.Menu menu, String itemId, Material fallback) {
        MobLootGuiConfig.Item item = menu.item(itemId);
        return item == null ? fallback : material(item.getMaterial(), fallback);
    }

    public static Material offMaterial(MobLootGuiConfig.Menu menu, String itemId, Material fallback) {
        MobLootGuiConfig.Item item = menu.item(itemId);
        return item == null ? fallback : material(item.getOffMaterial(), fallback);
    }

    static Material material(String name, Material fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        Material material = Material.matchMaterial(name);
        return material == null ? fallback : material;
    }

    static String name(MobLootGuiConfig.Menu menu, String itemId, String fallback) {
        MobLootGuiConfig.Item item = menu.item(itemId);
        if (item == null || item.getName() == null || item.getName().isBlank()) {
            return fallback;
        }
        return item.getName();
    }

    static String nameOverride(MobLootGuiConfig.Menu menu, String itemId) {
        MobLootGuiConfig.Item item = menu.item(itemId);
        if (item == null || item.getName() == null || item.getName().isBlank()) {
            return null;
        }
        return item.getName();
    }

    static List<Component> lore(MobLootGuiConfig.Menu menu, String itemId, List<Component> fallback,
                                MiniMessagePlaceholder... placeholders) {
        MobLootGuiConfig.Item item = menu.item(itemId);
        if (item == null || item.getLore() == null || item.getLore().isEmpty()) {
            return fallback;
        }

        List<Component> configuredLore = new ArrayList<>(item.getLore().size());
        for (String line : item.getLore()) {
            configuredLore.add(AdventureUtils.formatComponent(line, placeholders));
        }
        return configuredLore;
    }

    public static void applyText(MobLootGuiConfig.Menu menu, String itemId, ItemStack item,
                                 MiniMessagePlaceholder... placeholders) {
        String name = nameOverride(menu, itemId);
        if (name != null) {
            AdventureUtils.formatItemName(item, name, placeholders);
        }

        MobLootGuiConfig.Item settings = menu.item(itemId);
        if (settings == null || settings.getLore() == null || settings.getLore().isEmpty()) {
            return;
        }
        List<Component> configuredLore = new ArrayList<>(settings.getLore().size());
        for (String line : settings.getLore()) {
            configuredLore.add(AdventureUtils.formatComponent(line, placeholders));
        }
        AdventureUtils.formatItemLore(item, configuredLore);
    }
}
