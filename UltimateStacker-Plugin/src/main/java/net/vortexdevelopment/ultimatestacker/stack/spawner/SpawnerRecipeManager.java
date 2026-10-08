package net.vortexdevelopment.ultimatestacker.stack.spawner;

import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.annotation.lifecycle.PostConstruct;
import com.songoda.core.hooks.internal.ReloadHook;
import net.vortexdevelopment.ultimatestacker.UltimateStacker;
import net.vortexdevelopment.ultimatestacker.config.SpawnerRecipeConfig;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;

import java.math.BigInteger;
import java.util.Map;

@Component
public class SpawnerRecipeManager implements ReloadHook {

    @Inject
    private SpawnerRecipeConfig recipeConfig;
    
    @Inject
    private SpawnerItemHandler spawnerItemHandler; // To format the result item properly

    @PostConstruct
    private void init() {
        registerRecipes();
    }

    public void registerRecipes() {
        // Clear existing recipes from this plugin
        // Note: Generic removal is hard without tracking keys.
        // We will use a consistent key pattern: "ultimatestacker:spawner_recipe_<mob>"
        
        for (EntityType type : EntityType.values()) {
            NamespacedKey key = new NamespacedKey(UltimateStacker.getInstance(), "spawner_recipe_" + type.name().toLowerCase());
            Bukkit.removeRecipe(key);
        }

        // Register new recipes
        for (Map.Entry<String, SpawnerRecipeConfig.SpawnerRecipe> entry : recipeConfig.getRecipes().entrySet()) {
            EntityType type;
            try {
                type = EntityType.valueOf(entry.getKey());
            } catch (IllegalArgumentException e) {
                continue;
            }
            SpawnerRecipeConfig.SpawnerRecipe recipe = entry.getValue();
            
            if (recipe.getIngredients().isEmpty()) continue;
            
            NamespacedKey key = new NamespacedKey(UltimateStacker.getInstance(), "spawner_recipe_" + type.name().toLowerCase());
            
            // Create Result Item
            ItemStack result = spawnerItemHandler.createSpawnerItem(type, BigInteger.ONE);

            if (recipe.isShapeless()) {
                ShapelessRecipe shapeless = new ShapelessRecipe(key, result);
                for (Map.Entry<String, ItemStack> ingredient : recipe.getIngredients().entrySet()) {
                     char charKey = ingredient.getKey().charAt(0);
                     if (recipe.getShape() != null) {
                         int count = 0;
                         for(String row : recipe.getShape()) {
                             for(char c : row.toCharArray()) {
                                 if(c == charKey) count++;
                             }
                         }
                         for(int i=0; i<count; i++) {
                             shapeless.addIngredient(new RecipeChoice.ExactChoice(ingredient.getValue()));
                         }
                     }
                }
                Bukkit.addRecipe(shapeless);
                
            } else {
                if (recipe.getShape() == null || recipe.getShape().isEmpty()) continue;
                
                ShapedRecipe shaped = new ShapedRecipe(key, result);
                String[] shapeArray = recipe.getShape().toArray(new String[0]);
                shaped.shape(shapeArray);
                
                for (Map.Entry<String, ItemStack> ingredient : recipe.getIngredients().entrySet()) {
                    shaped.setIngredient(ingredient.getKey().charAt(0), new RecipeChoice.ExactChoice(ingredient.getValue()));
                }
                
                Bukkit.addRecipe(shaped);
            }
        }
    }

    @Override
    public void onReload() {
        registerRecipes();
    }
}
