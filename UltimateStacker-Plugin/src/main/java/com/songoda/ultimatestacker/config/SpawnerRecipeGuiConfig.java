package com.songoda.ultimatestacker.config;

import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;

@Getter
@YamlConfiguration(file = "gui/spawner-recipes.yml")
public class SpawnerRecipeGuiConfig {

    @Key("Main Menu")
    @NewLineAfter
    private MainMenu mainMenu = new MainMenu();

    @Key("Recipe Editor")
    @NewLineAfter
    private RecipeEditor recipeEditor = new RecipeEditor();

    @Data
    @NoArgsConstructor
    @YamlItem
    public static class MainMenu {
        @NewLineAfter
        private String title = "<gradient:#9200B7:#137FFF>Spawner Recipes</gradient>";
        @NewLineAfter
        private int rows = 6;
        @Key("Border Material")
        @NewLineAfter
        private String borderMaterial = "BLACK_STAINED_GLASS_PANE";
        @Key("Items Per Page")
        @NewLineAfter
        private int itemsPerPage = 28;
        @Key("Item Columns")
        @NewLineAfter
        private int itemColumns = 7;
        @Key("Item Start X")
        @NewLineAfter
        private int itemStartX = 1;
        @Key("Item Start Y")
        @NewLineAfter
        private int itemStartY = 1;
        @Key("Entity Icon Fallback")
        @NewLineAfter
        private String entityIconFallback = "SPAWNER";
        @Key("Entity Name")
        @NewLineAfter
        private String entityName = "<gradient:#9200B7:#137FFF><entity></gradient>";
        @Key("Has Recipe Value")
        @NewLineAfter
        private String hasRecipeValue = "Yes";
        @Key("Missing Recipe Value")
        @NewLineAfter
        private String missingRecipeValue = "No";
        @Key("Has Recipe Lore")
        @NewLineAfter
        private String hasRecipeLore = "<primary-color>Has Recipe: <secondary-color><status>";
        @Key("Missing Recipe Lore")
        @NewLineAfter
        private String missingRecipeLore = "<primary-color>Has Recipe: <red><status>";
        @Key("Edit Recipe Lore")
        @NewLineAfter
        private String editRecipeLore = "<primary-color>Click to edit recipe";
        @Key("Previous Material")
        @NewLineAfter
        private String previousMaterial = "ARROW";
        @Key("Previous Name")
        @NewLineAfter
        private String previousName = "<primary-color>Previous";
        @Key("Previous X")
        @NewLineAfter
        private int previousX = 2;
        @Key("Previous Y")
        @NewLineAfter
        private int previousY = 5;
        @Key("Next Material")
        @NewLineAfter
        private String nextMaterial = "ARROW";
        @Key("Next Name")
        @NewLineAfter
        private String nextName = "<primary-color>Next Page";
        @Key("Next X")
        @NewLineAfter
        private int nextX = 6;
        @Key("Next Y")
        @NewLineAfter
        private int nextY = 5;
    }

    @Data
    @NoArgsConstructor
    @YamlItem
    public static class RecipeEditor {
        @Key("Title")
        @NewLineAfter
        private String title = "<gradient:#9200B7:#137FFF>Recipe: <entity></gradient>";
        @NewLineAfter
        private int rows = 6;
        @Key("Background Material")
        @NewLineAfter
        private String backgroundMaterial = "LIGHT_BLUE_STAINED_GLASS_PANE";
        @Key("Background Name")
        @NewLineAfter
        private String backgroundName = " ";
        @Key("Empty Slot Material")
        @NewLineAfter
        private String emptySlotMaterial = "LIGHT_GRAY_STAINED_GLASS_PANE";
        @Key("Empty Slot Name")
        @NewLineAfter
        private String emptySlotName = "<gray>Empty Slot";
        @Key("Grid Start X")
        @NewLineAfter
        private int gridStartX = 3;
        @Key("Grid Start Y")
        @NewLineAfter
        private int gridStartY = 1;
        @Key("Toggle Material")
        @NewLineAfter
        private String toggleMaterial = "COMPASS";
        @Key("Toggle Name")
        @NewLineAfter
        private String toggleName = "<primary-color>Recipe Type: <secondary-color><type>";
        @Key("Shaped Text")
        @NewLineAfter
        private String shapedText = "Shaped";
        @Key("Shapeless Text")
        @NewLineAfter
        private String shapelessText = "Shapeless";
        @Key("Toggle X")
        @NewLineAfter
        private int toggleX = 1;
        @Key("Toggle Y")
        @NewLineAfter
        private int toggleY = 2;
        @Key("Save Material")
        @NewLineAfter
        private String saveMaterial = "LIME_DYE";
        @Key("Save Name")
        @NewLineAfter
        private String saveName = "<primary-color>Save Recipe";
        @Key("Save X")
        @NewLineAfter
        private int saveX = 7;
        @Key("Save Y")
        @NewLineAfter
        private int saveY = 2;
        @Key("Delete Material")
        @NewLineAfter
        private String deleteMaterial = "RED_DYE";
        @Key("Delete Name")
        @NewLineAfter
        private String deleteName = "<primary-color>Delete Recipe";
        @Key("Delete X")
        @NewLineAfter
        private int deleteX = 7;
        @Key("Delete Y")
        @NewLineAfter
        private int deleteY = 3;
        @Key("Back Material")
        @NewLineAfter
        private String backMaterial = "ARROW";
        @Key("Back Name")
        @NewLineAfter
        private String backName = "<primary-color>Back";
        @Key("Back X")
        @NewLineAfter
        private int backX = 0;
        @Key("Back Y")
        @NewLineAfter
        private int backY = 5;
        @Key("Recipe Stored Message")
        @NewLineAfter
        private String recipeStoredMessage = "<primary-color>Recipe stored!";
        @Key("Recipe Deleted Message")
        @NewLineAfter
        private String recipeDeletedMessage = "<primary-color>Recipe deleted!";
    }
}
