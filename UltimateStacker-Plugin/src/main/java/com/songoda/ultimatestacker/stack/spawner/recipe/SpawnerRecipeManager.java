package com.songoda.ultimatestacker.stack.spawner.recipe;

import com.songoda.core.compatibility.ServerProject;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.hooks.internal.ReloadHook;
import com.songoda.core.vinject.annotation.RegisterReloadHook;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.config.SpawnerRecipeConfig;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerItemHandler;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.annotation.lifecycle.PostConstruct;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;

import java.math.BigInteger;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
@RegisterReloadHook
public class SpawnerRecipeManager implements ReloadHook {

    @Inject
    private SpawnerRecipeConfig recipeConfig;

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private SpawnerItemHandler spawnerItemHandler; // To format the result item properly

    @PostConstruct
    private void init() {
        registerRecipes();
    }

    public void registerRecipes() {
        runOnGlobalScheduler(this::registerRecipesOnGlobalScheduler);
    }

    public boolean hasRecipe(EntityType entityType) {
        return recipeConfig.hasRecipe(entityType.name());
    }

    public SpawnerRecipeConfig.SpawnerRecipe getRecipeCopy(EntityType entityType) {
        return recipeConfig.getRecipeCopy(entityType.name());
    }

    public void saveRecipe(EntityType entityType, SpawnerRecipeConfig.SpawnerRecipe recipe, Runnable onComplete) {
        runOnGlobalScheduler(() -> {
            recipeConfig.setRecipe(entityType.name(), recipe);
            recipeConfig.save();
            registerRecipesOnGlobalScheduler();
            onComplete.run();
        });
    }

    public void deleteRecipe(EntityType entityType, Runnable onComplete) {
        runOnGlobalScheduler(() -> {
            recipeConfig.removeRecipe(entityType.name());
            recipeConfig.save();
            registerRecipesOnGlobalScheduler();
            onComplete.run();
        });
    }

    private void registerRecipesOnGlobalScheduler() {
        // Clear existing recipes from this plugin
        // Note: Generic removal is hard without tracking keys.
        // We will use a consistent key pattern: "ultimatestacker:spawner_recipe_<mob>"

        for (EntityType type : EntityType.values()) {
            NamespacedKey key = new NamespacedKey(UltimateStacker.getInstance(), "spawner_recipe_" + type.name().toLowerCase(Locale.ROOT));
            Bukkit.removeRecipe(key);
        }

        if (!spawnerConfig.isRecipesEnabled()) {
            return;
        }

        // Register new recipes
        for (Map.Entry<String, SpawnerRecipeConfig.SpawnerRecipe> entry : recipeConfig.snapshotRecipes().entrySet()) {
            String configuredType = entry.getKey();
            if (configuredType == null || configuredType.isBlank()) {
                logInvalidRecipe(String.valueOf(configuredType), "entity type is missing");
                continue;
            }

            EntityType type;
            try {
                type = EntityType.valueOf(configuredType.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                logInvalidRecipe(configuredType, "entity type is not recognized");
                continue;
            }
            try {
                registerRecipe(type, entry.getValue());
            } catch (RuntimeException exception) {
                UltimateStacker.getInstance().getLogger().warning("Skipping spawner recipe for " + configuredType
                        + " because it is invalid: " + exception.getMessage());
            }
        }
    }

    private void runOnGlobalScheduler(Runnable task) {
        if (!ServerProject.isFolia() && Bukkit.isPrimaryThread()) {
            task.run();
            return;
        }
        SchedulerUtils.runTask(UltimateStacker.getInstance(), task);
    }

    private void registerRecipe(EntityType type, SpawnerRecipeConfig.SpawnerRecipe recipe) {
        if (recipe == null || recipe.getIngredients() == null || recipe.getIngredients().isEmpty()) {
            logInvalidRecipe(type.name(), "ingredient list is empty");
            return;
        }

        Map<Character, ItemStack> ingredients = new LinkedHashMap<>();
        for (Map.Entry<String, ItemStack> ingredient : recipe.getIngredients().entrySet()) {
            String ingredientKey = ingredient.getKey();
            ItemStack item = ingredient.getValue();
            if (ingredientKey == null || ingredientKey.length() != 1 || item == null || item.getType().isAir() || item.getAmount() <= 0) {
                logInvalidRecipe(type.name(), "an ingredient has an empty key or invalid item stack");
                continue;
            }
            ingredients.put(ingredientKey.charAt(0), item.clone());
        }
        if (ingredients.isEmpty()) {
            logInvalidRecipe(type.name(), "no valid ingredients remain");
            return;
        }

        List<String> shape = recipe.getShape();
        if (shape == null || shape.isEmpty()) {
            logInvalidRecipe(type.name(), "recipe shape is empty");
            return;
        }

        NamespacedKey key = new NamespacedKey(UltimateStacker.getInstance(),
                "spawner_recipe_" + type.name().toLowerCase(Locale.ROOT));
        ItemStack result = spawnerItemHandler.createSpawnerItem(type, BigInteger.ONE);
        if (result == null || result.getType().isAir()) {
            logInvalidRecipe(type.name(), "result item could not be created");
            return;
        }

        if (recipe.isShapeless()) {
            ShapelessRecipe shapeless = new ShapelessRecipe(key, result);
            int ingredientCount = 0;
            for (String row : shape) {
                if (row == null) {
                    logInvalidRecipe(type.name(), "recipe shape contains a null row");
                    return;
                }
                for (char ingredientKey : row.toCharArray()) {
                    if (ingredientKey == ' ') {
                        continue;
                    }
                    ItemStack ingredient = ingredients.get(ingredientKey);
                    if (ingredient == null) {
                        logInvalidRecipe(type.name(), "recipe shape references a missing ingredient " + ingredientKey);
                        return;
                    }
                    if (++ingredientCount > 9) {
                        logInvalidRecipe(type.name(), "shapeless recipe contains more than nine ingredients");
                        return;
                    }
                    shapeless.addIngredient(new RecipeChoice.ExactChoice(ingredient.clone()));
                }
            }
            if (ingredientCount == 0) {
                logInvalidRecipe(type.name(), "shapeless recipe has no ingredients in its shape");
                return;
            }
            Bukkit.addRecipe(shapeless);
            return;
        }

        ShapedRecipe shaped = new ShapedRecipe(key, result);
        shaped.shape(shape.toArray(new String[0]));
        Set<Character> usedIngredients = new HashSet<>();
        for (String row : shape) {
            if (row == null) {
                logInvalidRecipe(type.name(), "recipe shape contains a null row");
                return;
            }
            for (char ingredientKey : row.toCharArray()) {
                if (ingredientKey == ' ') {
                    continue;
                }
                ItemStack ingredient = ingredients.get(ingredientKey);
                if (ingredient == null) {
                    logInvalidRecipe(type.name(), "recipe shape references a missing ingredient " + ingredientKey);
                    return;
                }
                usedIngredients.add(ingredientKey);
            }
        }
        if (usedIngredients.isEmpty()) {
            logInvalidRecipe(type.name(), "shaped recipe has no ingredients in its shape");
            return;
        }
        for (Map.Entry<Character, ItemStack> ingredient : ingredients.entrySet()) {
            if (usedIngredients.contains(ingredient.getKey())) {
                shaped.setIngredient(ingredient.getKey(), new RecipeChoice.ExactChoice(ingredient.getValue().clone()));
            }
        }
        Bukkit.addRecipe(shaped);
    }

    private void logInvalidRecipe(String type, String reason) {
        UltimateStacker.getInstance().getLogger().warning("Skipping spawner recipe for " + type + ": " + reason + ".");
    }

    @Override
    public void onReload() {
        registerRecipes();
    }
}
