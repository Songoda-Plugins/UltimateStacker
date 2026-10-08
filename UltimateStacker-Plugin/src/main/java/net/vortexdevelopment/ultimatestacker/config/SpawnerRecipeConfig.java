package net.vortexdevelopment.ultimatestacker.config;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Getter
@YamlConfiguration(file = "spawner_recipes.yml")
public class SpawnerRecipeConfig {

    @Key("Recipes")
    private Map<String, SpawnerRecipe> recipes = new HashMap<>();

    public void save() {
         ConfigurationContainer.getInstance().saveConfig(SpawnerRecipeConfig.class);
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    @YamlItem
    public static class SpawnerRecipe {
        @Key("Result Is Spawners")
        private boolean resultIsSpawners = true;
        
        @Key("Shapeless")
        private boolean shapeless = false;
        
        @Key("Shape")
        private List<String> shape = new java.util.ArrayList<>();
        
        @Key("Ingredients")
        private Map<String, ItemStack> ingredients = new HashMap<>();
    }
}
