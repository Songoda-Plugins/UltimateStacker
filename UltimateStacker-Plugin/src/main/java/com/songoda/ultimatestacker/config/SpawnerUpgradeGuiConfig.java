package com.songoda.ultimatestacker.config;

import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;

import java.util.ArrayList;
import java.util.List;

@Getter
@YamlConfiguration(file = "gui/spawner-upgrade.yml")
public class SpawnerUpgradeGuiConfig {

    @Key("Title")
    @NewLineAfter
    private String title = "<gradient:#9200B7:#137FFF>Spawner Upgrades</gradient>";

    @Key("Rows")
    @NewLineAfter
    private int rows = 4;

    @Key("Filler")
    @NewLineAfter
    private Filler filler = new Filler();

    @Key("Items")
    @NewLineAfter
    private Items items = new Items();

    @Data
    @NoArgsConstructor
    @YamlItem
    public static class Filler {
        @NewLineAfter
        private String material = "BLACK_STAINED_GLASS_PANE";
        @NewLineAfter
        private String name = " ";
    }

    @Data
    @NoArgsConstructor
    @YamlItem
    public static class Items {
        @Key("Stack Display")
        @NewLineAfter
        private Item stackDisplay = new Item("SPAWNER", 4, 1, "<primary-color>Stack: <secondary-color><amount>", List.of());
        @Key("Spawn Rate")
        @NewLineAfter
        private Item spawnRate = new Item("CLOCK", 2, 1, "<primary-color>Upgrade Spawn Rate", upgradeLore());
        @Key("Max Entities")
        @NewLineAfter
        private Item maxEntities = new Item("ZOMBIE_HEAD", 4, 1, "<primary-color>Upgrade Max Entities", upgradeLore());
        @Key("Spawn Range")
        @NewLineAfter
        private Item spawnRange = new Item("COMPASS", 6, 1, "<primary-color>Upgrade Spawn Range", upgradeLore());
        @Key("Spawn Count")
        @NewLineAfter
        private Item spawnCount = new Item("EGG", 4, 2, "<primary-color>Upgrade Spawn Count", upgradeLore());
        @Key("Close")
        @NewLineAfter
        private Item close = new Item("BARRIER", 4, 3, "<primary-color>Close", List.of());

        private static List<String> upgradeLore() {
            return List.of("<primary-color>Level: <secondary-color><level>/<max>",
                    "<primary-color>Cost: <secondary-color><cost>", "", "<primary-color>Click to upgrade");
        }
    }

    @Data
    @NoArgsConstructor
    @YamlItem
    public static class Item {
        @Key("Material")
        @NewLineAfter
        private String material = "STONE";
        @Key("Off Material")
        @NewLineAfter
        private String offMaterial = "";
        @Key("X")
        @NewLineAfter
        private int x;
        @Key("Y")
        @NewLineAfter
        private int y;
        @Key("Name")
        @NewLineAfter
        private String name = " ";
        @Key("Lore")
        @NewLineAfter
        private List<String> lore = new ArrayList<>();
        @Key("Action")
        @NewLineAfter
        private String action = "";
        @Key("Left Action")
        @NewLineAfter
        private String leftAction = "";
        @Key("Right Action")
        @NewLineAfter
        private String rightAction = "";
        @Key("Condition")
        @NewLineAfter
        private String condition = "";

        public Item(String material, int x, int y, String name, List<String> lore) {
            this.material = material;
            this.x = x;
            this.y = y;
            this.name = name;
            this.lore = lore;
        }
    }
}
