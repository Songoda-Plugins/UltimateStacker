package com.songoda.ultimatestacker.config;

import lombok.Data;
import lombok.NoArgsConstructor;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@YamlConfiguration(file = "gui/mob-loot-editor.yml")
@Data
public class MobLootGuiConfig {

    @Key("Selector")
    @NewLineAfter
    private Menu selector = new Menu();

    @Key("Table Editor")
    @NewLineAfter
    private Menu tableEditor = new Menu();

    @Key("Entry Editor")
    @NewLineAfter
    private Menu entryEditor = new Menu();

    @Data
    @NoArgsConstructor
    @YamlItem
    public static class Menu {
        @NewLineAfter
        private String title = "<gradient:#9200B7:#137FFF>Mob Loot Editor</gradient>";
        @NewLineAfter
        private int rows = 6;
        @NewLineAfter
        private String filler = "BLACK_STAINED_GLASS_PANE";

        @Key("Items Per Page")
        @NewLineAfter
        private int itemsPerPage = 28;
        @NewLineAfter
        private int columns = 7;

        @Key("Item Start X")
        @NewLineAfter
        private int itemStartX = 1;
        @Key("Item Start Y")
        @NewLineAfter
        private int itemStartY = 1;

        @Key("Items")
        @NewLineAfter
        private Map<String, Item> items = new LinkedHashMap<>();

        public Item item(String id) {
            return items == null ? null : items.get(id);
        }
    }

    @Data
    @NoArgsConstructor
    @YamlItem
    public static class Item {
        @NewLineAfter
        private int x;
        @NewLineAfter
        private int y;
        @NewLineAfter
        private String material;

        @Key("Off Material")
        @NewLineAfter
        private String offMaterial;

        @NewLineAfter
        private String name;

        @NewLineAfter
        private List<String> lore = new ArrayList<>();
    }
}
