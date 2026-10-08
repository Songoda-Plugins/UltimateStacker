package net.vortexdevelopment.ultimatestacker.stack.spawner;

import net.kyori.adventure.text.Component;
import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.core.gui.Gui;
import com.songoda.core.gui.ItemStackBuilder;
import com.songoda.core.text.AdventureUtils;
import net.vortexdevelopment.ultimatestacker.config.SpawnerRecipeConfig;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@net.vortexdevelopment.vinject.annotation.component.Component
public class SpawnerRecipeGui {

    @Inject
    private SpawnerRecipeConfig recipeConfig;

    @Inject
    private SpawnerRecipeManager recipeManager;

    public void openMainMenu(Player player) {
        openMainMenu(player, 0);
    }

    public void openMainMenu(Player player, int page) {
        Gui gui = new Gui("<gradient:#9200B7:#137FFF>Spawner Recipes</gradient>", 6);
        gui.fillBorder(new ItemStack(Material.BLACK_STAINED_GLASS_PANE));

        List<EntityType> entityTypes = new ArrayList<>();
        for (EntityType type : EntityType.values()) {
            if (type.isAlive() && type.isSpawnable()) {
                entityTypes.add(type);
            }
        }
        entityTypes.sort((a, b) -> a.name().compareTo(b.name()));

        int itemsPerPage = 28;
        int maxPages = (int) Math.ceil((double) entityTypes.size() / itemsPerPage);
        int start = page * itemsPerPage;
        int end = Math.min(start + itemsPerPage, entityTypes.size());

        for (int i = start; i < end; i++) {
            EntityType entityType = entityTypes.get(i);
            int index = i - start;
            int x = (index % 7) + 1;
            int y = (index / 7) + 1;

            boolean hasRecipe = recipeConfig.getRecipes().containsKey(entityType.name());
            
            ItemStack item = new ItemStackBuilder()
                    .setType(getSpawnEggIcon(entityType))
                    .setDisplayName("<gradient:#9200B7:#137FFF>" + formatEntityTypeName(entityType) + "</gradient>")
                    .build();

            List<Component> lore = new ArrayList<>();
            lore.add(AdventureUtils.formatComponent(hasRecipe ? "<primary-color>Has Recipe: <secondary-color>Yes" : "<primary-color>Has Recipe: <red>No"));
            lore.add(Component.empty());
            lore.add(AdventureUtils.formatComponent("<primary-color>Click to edit recipe"));
            AdventureUtils.appendItemLore(item, lore);

            gui.addItem(item, (event, g, iItem) -> {
                event.setCancelled(true);
                openRecipeEditor(player, entityType);
            }, x, y);
        }
        
        // Navigation
        if (page > 0) {
            ItemStack prev = new ItemStackBuilder().setType(Material.ARROW).setDisplayName("<primary-color>Previous").build();
            gui.addItem(prev, (ev, g, i) -> { ev.setCancelled(true); openMainMenu(player, page - 1); }, 2, 5);
        }
        if (page < maxPages - 1) {
            ItemStack next = new ItemStackBuilder().setType(Material.ARROW).setDisplayName("<primary-color>Next Page").build();
            gui.addItem(next, (ev, g, i) -> { ev.setCancelled(true); openMainMenu(player, page + 1); }, 6, 5);
        }

        gui.open(player);
    }

    public void openRecipeEditor(Player player, EntityType entityType) {
        Gui gui = new Gui("<gradient:#9200B7:#137FFF>Recipe: " + formatEntityTypeName(entityType) + "</gradient>", 6);
        
        // Fill background with light blue panes (0-indexed: x=0..8, y=0..5)
        ItemStack fillItem = new ItemStackBuilder()
                .setType(Material.LIGHT_BLUE_STAINED_GLASS_PANE)
                .setDisplayName(" ")
                .build();
        
        for (int r = 0; r < 6; r++) {
            for (int c = 0; c < 9; c++) {
               gui.addItem(fillItem, (e,g,i) -> e.setCancelled(true), c, r);
            }
        }

        // Get existing recipe or empty
        SpawnerRecipeConfig.SpawnerRecipe recipe = recipeConfig.getRecipes().computeIfAbsent(entityType.name(), k -> new SpawnerRecipeConfig.SpawnerRecipe());
        
        // Initialize working grid from recipe (3x3)
        ItemStack[] craftingGrid = new ItemStack[9];
        if (recipe.getShape() != null && !recipe.getShape().isEmpty()) {
            for (int r = 0; r < recipe.getShape().size() && r < 3; r++) {
                String row = recipe.getShape().get(r);
                for (int c = 0; c < row.length() && c < 3; c++) {
                    char charKey = row.charAt(c);
                    String stringKey = String.valueOf(charKey);
                    if (charKey != ' ' && recipe.getIngredients().containsKey(stringKey)) {
                        craftingGrid[r * 3 + c] = recipe.getIngredients().get(stringKey).clone();
                    }
                }
            }
        }

        // Drop Items for the Grid (0-indexed: x=3,4,5 y=1,2,3)
        for (int i = 0; i < 9; i++) {
            int gridX = (i % 3) + 3;
            int gridY = (i / 3) + 1;
            
            ItemStack existing = craftingGrid[i];
            
            // Placeholder for empty slot to ensure listener works and looks like a slot
            ItemStack emptySlot = new ItemStackBuilder()
                .setType(Material.LIGHT_GRAY_STAINED_GLASS_PANE)
                .setDisplayName("§7Empty Slot")
                .build();
                
            ItemStack visualItem = existing != null ? existing : emptySlot;
            
            // We need to capture 'i' for the lambda
            int finalI = i;

            gui.addItem(visualItem, (event, g, item) -> {
                event.setCancelled(true);
                
                ItemStack cursor = event.getWhoClicked().getItemOnCursor();
                
                if (event.isLeftClick()) {
                     if (cursor != null && cursor.getType() != Material.AIR) {
                         // Place COPY
                         ItemStack clone = cursor.clone();
                         clone.setAmount(1);
                         craftingGrid[finalI] = clone;
                         g.getInventory().setItem(event.getSlot(), clone);
                     }
                } else if (event.isRightClick()) {
                     // Remove item from grid
                     craftingGrid[finalI] = null;
                     g.getInventory().setItem(event.getSlot(), emptySlot);
                }
            }, gridX, gridY);
        }

        // Shaped/Shapeless Toggle - Middle Left
        ItemStack toggleItem = new ItemStackBuilder()
                .setType(Material.COMPASS)
                .setDisplayName("<primary-color>Recipe Type: <secondary-color>" + (recipe.isShapeless() ? "Shapeless" : "Shaped"))
                .build();
        
        gui.addItem(toggleItem, (event, g, item) -> {
            event.setCancelled(true);
            recipe.setShapeless(!recipe.isShapeless());
            ItemStack newToggle = new ItemStackBuilder()
                .setType(Material.COMPASS)
                .setDisplayName("<primary-color>Recipe Type: <secondary-color>" + (recipe.isShapeless() ? "Shapeless" : "Shaped"))
                .build();
            g.getInventory().setItem(event.getSlot(), newToggle);
        }, 1, 2);

        // Save Button - Middle Right
        ItemStack saveButton = new ItemStackBuilder()
                .setType(Material.LIME_DYE)
                .setDisplayName("<primary-color>Save Recipe")
                .build();
        
        gui.addItem(saveButton, (event, g, item) -> {
            event.setCancelled(true);
            
            Map<ItemStack, Character> itemToChar = new HashMap<>();
            Map<String, ItemStack> stringToItem = new HashMap<>();
            char currentChar = 'A';
            
            for(ItemStack is : craftingGrid) {
                if (is != null && is.getType() != Material.AIR) {
                    boolean found = false;
                    for (Map.Entry<ItemStack, Character> entry : itemToChar.entrySet()) {
                        if (entry.getKey().isSimilar(is)) {
                            found = true;
                            break;
                        }
                    }
                    
                    if (!found) {
                        itemToChar.put(is, currentChar);
                        stringToItem.put(String.valueOf(currentChar), is.clone());
                        currentChar++;
                    }
                }
            }
            
            List<String> shape = new ArrayList<>();
            for (int row = 0; row < 3; row++) {
                StringBuilder rowStr = new StringBuilder();
                for (int col = 0; col < 3; col++) {
                    ItemStack is = craftingGrid[row * 3 + col];
                    if (is != null && is.getType() != Material.AIR) {
                        char c = ' ';
                        for (Map.Entry<ItemStack, Character> entry : itemToChar.entrySet()) {
                            if (entry.getKey().isSimilar(is)) {
                                c = entry.getValue();
                                break;
                            }
                        }
                        rowStr.append(c);
                    } else {
                        rowStr.append(' ');
                    }
                }
                shape.add(rowStr.toString());
            }

            recipe.setIngredients(stringToItem);
            recipe.setShape(shape);
            recipeConfig.save();
            recipeManager.registerRecipes();
            
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Recipe stored!"), player);
            // Keep GUI open as requested
        }, 7, 2);

        // Delete Button - Below Save
        ItemStack deleteButton = new ItemStackBuilder()
                .setType(Material.RED_DYE)
                .setDisplayName("<primary-color>Delete Recipe")
                .build();
        
        gui.addItem(deleteButton, (event, g, item) -> {
            event.setCancelled(true);
            recipeConfig.getRecipes().remove(entityType.name());
            recipeConfig.save();
            recipeManager.registerRecipes();
            AdventureUtils.sendMessage(AdventureUtils.formatComponent("<primary-color>Recipe deleted!"), player);
            
            // Clear grid and stay in GUI
            for (int i = 0; i < 9; i++) {
                craftingGrid[i] = null;
                int gridX = (i % 3) + 3;
                int gridY = (i / 3) + 1;
                ItemStack emptySlot = new ItemStackBuilder()
                    .setType(Material.LIGHT_GRAY_STAINED_GLASS_PANE)
                    .setDisplayName("§7Empty Slot")
                    .build();
                g.getInventory().setItem(gridY * 9 + gridX, emptySlot);
            }
            recipe.setShape(new ArrayList<>());
            recipe.setIngredients(new HashMap<>());
        }, 7, 3);
        
        // Back Button - Bottom Left (x=0, y=5)
        ItemStack backButton = new ItemStackBuilder()
                .setType(Material.ARROW)
                .setDisplayName("<primary-color>Back")
                .build();
        gui.addItem(backButton, (event, g, item) -> {
            event.setCancelled(true);
            openMainMenu(player);
        }, 0, 5);

        // Allow picking up items from inventory
        gui.setOnBottomClick(event -> {
            if (event.getCurrentItem() != null && event.getCurrentItem().getType() != Material.AIR) {
                // If picking up (cursor is empty)
                if (event.getWhoClicked().getItemOnCursor().getType() == Material.AIR) {
                    ItemStack toPick = event.getCurrentItem().clone();
                    event.getWhoClicked().setItemOnCursor(toPick);
                    event.setCurrentItem(null);
                } else {
                    // If swapping or placing back
                    ItemStack onCursor = event.getWhoClicked().getItemOnCursor().clone();
                    ItemStack inSlot = event.getCurrentItem().clone();
                    event.getWhoClicked().setItemOnCursor(inSlot);
                    event.setCurrentItem(onCursor);
                }
            } else if (event.getWhoClicked().getItemOnCursor().getType() != Material.AIR) {
                // Placing in empty slot
                event.setCurrentItem(event.getWhoClicked().getItemOnCursor());
                event.getWhoClicked().setItemOnCursor(null);
            }
            event.setCancelled(true); // We handled it manually
        });

        gui.open(player);
    }

    
    private Material getSpawnEggIcon(EntityType type) {
        String name = type.name();
        Material material = Material.getMaterial(name + "_SPAWN_EGG");
        if (material == null) material = Material.SPAWNER;
        return material;
    }

    private String formatEntityTypeName(EntityType entityType) {
        String name = entityType.name().toLowerCase().replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder formatted = new StringBuilder();

        for (String word : words) {
            if (!formatted.isEmpty()) {
                formatted.append(" ");
            }
            formatted.append(word.substring(0, 1).toUpperCase())
                    .append(word.substring(1));
        }

        return formatted.toString();
    }
}
