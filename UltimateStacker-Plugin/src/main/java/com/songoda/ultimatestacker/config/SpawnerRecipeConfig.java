package com.songoda.ultimatestacker.config;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Getter
@YamlConfiguration(file = "spawner_recipes.yml")
public class SpawnerRecipeConfig {

    @Key("Recipes")
    private Map<String, SpawnerRecipe> recipes = createExampleRecipes();

    private static Map<String, SpawnerRecipe> createExampleRecipes() {
        Map<String, SpawnerRecipe> examples = new LinkedHashMap<>();
        examples.put(EntityType.ZOMBIE.name(), createExampleRecipe(Material.ZOMBIE_SPAWN_EGG));
        examples.put(EntityType.SKELETON.name(), createExampleRecipe(Material.SKELETON_SPAWN_EGG));
        return examples;
    }

    private static SpawnerRecipe createExampleRecipe(Material spawnEgg) {
        Map<String, ItemStack> ingredients = new LinkedHashMap<>();
        ingredients.put("I", new ItemStack(Material.IRON_INGOT));
        ingredients.put("E", new ItemStack(spawnEgg));
        return new SpawnerRecipe(true, false, List.of("III", "IEI", "III"), ingredients);
    }

    private static SpawnerRecipe copyRecipe(SpawnerRecipe recipe) {
        if (recipe == null) {
            return new SpawnerRecipe();
        }

        SpawnerRecipe copy = new SpawnerRecipe();
        copy.setResultIsSpawners(recipe.isResultIsSpawners());
        copy.setShapeless(recipe.isShapeless());
        copy.setShape(recipe.getShape() == null ? new ArrayList<>() : new ArrayList<>(recipe.getShape()));

        Map<String, ItemStack> ingredients = new LinkedHashMap<>();
        if (recipe.getIngredients() != null) {
            for (Map.Entry<String, ItemStack> ingredient : recipe.getIngredients().entrySet()) {
                ItemStack item = ingredient.getValue();
                ingredients.put(ingredient.getKey(), item == null ? null : item.clone());
            }
        }
        copy.setIngredients(ingredients);
        return copy;
    }

    public synchronized void save() {
        ConfigurationContainer.getInstance().saveConfig(SpawnerRecipeConfig.class);
    }

    public synchronized Map<String, SpawnerRecipe> snapshotRecipes() {
        Map<String, SpawnerRecipe> snapshot = new LinkedHashMap<>();
        for (Map.Entry<String, SpawnerRecipe> entry : recipes.entrySet()) {
            snapshot.put(entry.getKey(), copyRecipe(entry.getValue()));
        }
        return Collections.unmodifiableMap(snapshot);
    }

    public synchronized SpawnerRecipe getRecipeCopy(String key) {
        SpawnerRecipe recipe = recipes.get(key);
        return recipe == null ? new SpawnerRecipe() : copyRecipe(recipe);
    }

    public synchronized boolean hasRecipe(String key) {
        return recipes.containsKey(key);
    }

    public synchronized void setRecipe(String key, SpawnerRecipe recipe) {
        recipes.put(Objects.requireNonNull(key, "key"), copyRecipe(Objects.requireNonNull(recipe, "recipe")));
    }

    public synchronized void removeRecipe(String key) {
        recipes.remove(key);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @YamlItem
    public static class SpawnerRecipe {
        @Key("Result Is Spawners")
        @NewLineAfter
        private boolean resultIsSpawners = true;

        @Key("Shapeless")
        @NewLineAfter
        private boolean shapeless = false;

        @Key("Shape")
        @NewLineAfter
        private List<String> shape = new ArrayList<>();

        @Key("Ingredients")
        @NewLineAfter
        private Map<String, ItemStack> ingredients = new LinkedHashMap<>();
    }
}
