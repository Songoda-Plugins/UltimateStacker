package com.songoda.ultimatestacker.stack.spawner.gui;

import com.songoda.core.compatibility.ServerProject;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.gui.Gui;
import com.songoda.core.gui.ItemStackBuilder;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.config.SpawnerRecipeConfig;
import com.songoda.ultimatestacker.config.SpawnerRecipeGuiConfig;
import com.songoda.ultimatestacker.stack.spawner.recipe.SpawnerRecipeManager;
import net.kyori.adventure.text.Component;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@net.vortexdevelopment.vinject.annotation.component.Component
public class SpawnerRecipeGui {

    @Inject
    private SpawnerRecipeGuiConfig guiConfig;

    @Inject
    private SpawnerRecipeManager recipeManager;

    public void openMainMenu(Player player) {
        openMainMenu(player, 0);
    }

    public void openMainMenu(Player player, int page) {
        if (!SchedulerUtils.isOwnedByCurrentRegion(player)) {
            SchedulerUtils.runEntityTask(UltimateStacker.getInstance(), player, () -> openMainMenu(player, page));
            return;
        }

        SpawnerRecipeGuiConfig.MainMenu settings = guiConfig.getMainMenu();
        Gui gui = new Gui(AdventureUtils.formatComponent(settings.getTitle()), settings.getRows());
        gui.fillBorder(new ItemStack(resolveMaterial(settings.getBorderMaterial(), Material.BLACK_STAINED_GLASS_PANE)));

        List<EntityType> entityTypes = new ArrayList<>();
        for (EntityType type : EntityType.values()) {
            if (type.isAlive() && type.isSpawnable()) {
                entityTypes.add(type);
            }
        }
        entityTypes.sort((a, b) -> a.name().compareTo(b.name()));

        int itemsPerPage = Math.max(1, settings.getItemsPerPage());
        int itemColumns = Math.max(1, settings.getItemColumns());
        int maxPages = (int) Math.ceil((double) entityTypes.size() / itemsPerPage);
        int start = page * itemsPerPage;
        int end = Math.min(start + itemsPerPage, entityTypes.size());

        for (int i = start; i < end; i++) {
            EntityType entityType = entityTypes.get(i);
            int index = i - start;
            int x = (index % itemColumns) + settings.getItemStartX();
            int y = (index / itemColumns) + settings.getItemStartY();

            boolean hasRecipe = recipeManager.hasRecipe(entityType);

            ItemStack item = new ItemStackBuilder()
                    .setType(getSpawnEggIcon(entityType, settings))
                    .setDisplayName(settings.getEntityName(), new MiniMessagePlaceholder("entity", formatEntityTypeName(entityType)))
                    .build();

            List<Component> lore = new ArrayList<>();
            String status = hasRecipe ? settings.getHasRecipeValue() : settings.getMissingRecipeValue();
            String statusLore = hasRecipe ? settings.getHasRecipeLore() : settings.getMissingRecipeLore();
            lore.add(AdventureUtils.formatComponent(statusLore, new MiniMessagePlaceholder("status", status)));
            lore.add(Component.empty());
            lore.add(AdventureUtils.formatComponent(settings.getEditRecipeLore()));
            AdventureUtils.appendItemLore(item, lore);

            gui.addItem(item, (event, g, iItem) -> {
                event.setCancelled(true);
                openRecipeEditor(player, entityType);
            }, x, y);
        }

        // Navigation
        if (page > 0) {
            ItemStack prev = new ItemStackBuilder()
                    .setType(resolveMaterial(settings.getPreviousMaterial(), Material.ARROW))
                    .setDisplayName(settings.getPreviousName())
                    .build();
            gui.addItem(prev, (ev, g, i) -> {
                ev.setCancelled(true);
                openMainMenu(player, page - 1);
            }, settings.getPreviousX(), settings.getPreviousY());
        }
        if (page < maxPages - 1) {
            ItemStack next = new ItemStackBuilder()
                    .setType(resolveMaterial(settings.getNextMaterial(), Material.ARROW))
                    .setDisplayName(settings.getNextName())
                    .build();
            gui.addItem(next, (ev, g, i) -> {
                ev.setCancelled(true);
                openMainMenu(player, page + 1);
            }, settings.getNextX(), settings.getNextY());
        }

        gui.open(player);
    }

    public void openRecipeEditor(Player player, EntityType entityType) {
        if (!SchedulerUtils.isOwnedByCurrentRegion(player)) {
            SchedulerUtils.runEntityTask(UltimateStacker.getInstance(), player, () -> openRecipeEditor(player, entityType));
            return;
        }

        SpawnerRecipeGuiConfig.RecipeEditor settings = guiConfig.getRecipeEditor();
        Gui gui = new Gui(AdventureUtils.formatComponent(settings.getTitle(),
                new MiniMessagePlaceholder("entity", formatEntityTypeName(entityType))), settings.getRows());

        // Fill background with light blue panes (0-indexed: x=0..8, y=0..5)
        ItemStack fillItem = new ItemStackBuilder()
                .setType(resolveMaterial(settings.getBackgroundMaterial(), Material.LIGHT_BLUE_STAINED_GLASS_PANE))
                .setDisplayName(settings.getBackgroundName())
                .build();

        for (int r = 0; r < settings.getRows(); r++) {
            for (int c = 0; c < 9; c++) {
                gui.addItem(fillItem, (e, g, i) -> e.setCancelled(true), c, r);
            }
        }

        // Get existing recipe or empty
        SpawnerRecipeConfig.SpawnerRecipe recipe = recipeManager.getRecipeCopy(entityType);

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
            int gridX = (i % 3) + settings.getGridStartX();
            int gridY = (i / 3) + settings.getGridStartY();

            ItemStack existing = craftingGrid[i];

            // Placeholder for empty slot to ensure listener works and looks like a slot
            ItemStack emptySlot = new ItemStackBuilder()
                    .setType(resolveMaterial(settings.getEmptySlotMaterial(), Material.LIGHT_GRAY_STAINED_GLASS_PANE))
                    .setDisplayName(settings.getEmptySlotName())
                    .build();

            ItemStack visualItem = existing != null ? existing : emptySlot;

            // We need to capture 'i' for the lambda
            int finalI = i;

            gui.addItem(visualItem, (event, g, item) -> {
                event.setCancelled(true);

                ItemStack cursor = event.getWhoClicked().getItemOnCursor();

                if (event.isLeftClick()) {
                    if (cursor.getType() != Material.AIR) {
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
                .setType(resolveMaterial(settings.getToggleMaterial(), Material.COMPASS))
                .setDisplayName(settings.getToggleName(), new MiniMessagePlaceholder("type",
                        recipe.isShapeless() ? settings.getShapelessText() : settings.getShapedText()))
                .build();

        gui.addItem(toggleItem, (event, g, item) -> {
            event.setCancelled(true);
            recipe.setShapeless(!recipe.isShapeless());
            ItemStack newToggle = new ItemStackBuilder()
                    .setType(resolveMaterial(settings.getToggleMaterial(), Material.COMPASS))
                    .setDisplayName(settings.getToggleName(), new MiniMessagePlaceholder("type",
                            recipe.isShapeless() ? settings.getShapelessText() : settings.getShapedText()))
                    .build();
            g.getInventory().setItem(event.getSlot(), newToggle);
        }, settings.getToggleX(), settings.getToggleY());

        // Save Button - Middle Right
        ItemStack saveButton = new ItemStackBuilder()
                .setType(resolveMaterial(settings.getSaveMaterial(), Material.LIME_DYE))
                .setDisplayName(settings.getSaveName())
                .build();

        gui.addItem(saveButton, (event, g, item) -> {
            event.setCancelled(true);

            Map<ItemStack, Character> itemToChar = new HashMap<>();
            Map<String, ItemStack> stringToItem = new HashMap<>();
            char currentChar = 'A';

            for (ItemStack is : craftingGrid) {
                if (is != null && is.getType() != Material.AIR) {
                    if (findIngredientChar(itemToChar, is) == null) {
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
                        Character ingredientChar = findIngredientChar(itemToChar, is);
                        rowStr.append(ingredientChar == null ? ' ' : ingredientChar);
                    } else {
                        rowStr.append(' ');
                    }
                }
                shape.add(rowStr.toString());
            }

            recipe.setIngredients(stringToItem);
            recipe.setShape(shape);
            recipeManager.saveRecipe(entityType, recipe, () -> runOnPlayerThread(player, () -> {
                if (player.isOnline()) {
                    AdventureUtils.sendMessage(AdventureUtils.formatComponent(settings.getRecipeStoredMessage()), player);
                }
            }));
            // Keep GUI open as requested
        }, settings.getSaveX(), settings.getSaveY());

        // Delete Button - Below Save
        ItemStack deleteButton = new ItemStackBuilder()
                .setType(resolveMaterial(settings.getDeleteMaterial(), Material.RED_DYE))
                .setDisplayName(settings.getDeleteName())
                .build();

        gui.addItem(deleteButton, (event, g, item) -> {
            event.setCancelled(true);
            // Clear grid and stay in GUI
            for (int i = 0; i < 9; i++) {
                craftingGrid[i] = null;
                int gridX = (i % 3) + settings.getGridStartX();
                int gridY = (i / 3) + settings.getGridStartY();
                ItemStack emptySlot = new ItemStackBuilder()
                        .setType(resolveMaterial(settings.getEmptySlotMaterial(), Material.LIGHT_GRAY_STAINED_GLASS_PANE))
                        .setDisplayName(settings.getEmptySlotName())
                        .build();
                g.getInventory().setItem(gridY * 9 + gridX, emptySlot);
            }
            recipe.setShape(new ArrayList<>());
            recipe.setIngredients(new HashMap<>());
            recipeManager.deleteRecipe(entityType, () -> runOnPlayerThread(player, () -> {
                if (player.isOnline()) {
                    AdventureUtils.sendMessage(AdventureUtils.formatComponent(settings.getRecipeDeletedMessage()), player);
                }
            }));
        }, settings.getDeleteX(), settings.getDeleteY());

        // Back Button - Bottom Left (x=0, y=5)
        ItemStack backButton = new ItemStackBuilder()
                .setType(resolveMaterial(settings.getBackMaterial(), Material.ARROW))
                .setDisplayName(settings.getBackName())
                .build();
        gui.addItem(backButton, (event, g, item) -> {
            event.setCancelled(true);
            openMainMenu(player);
        }, settings.getBackX(), settings.getBackY());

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


    private Material getSpawnEggIcon(EntityType type, SpawnerRecipeGuiConfig.MainMenu settings) {
        String name = type.name();
        Material material = Material.getMaterial(name + "_SPAWN_EGG");
        if (material == null) {
            material = resolveMaterial(settings.getEntityIconFallback(), Material.SPAWNER);
        }
        return material;
    }

    private Character findIngredientChar(Map<ItemStack, Character> itemToChar, ItemStack item) {
        for (Map.Entry<ItemStack, Character> entry : itemToChar.entrySet()) {
            if (entry.getKey().isSimilar(item)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private Material resolveMaterial(String name, Material fallback) {
        Material material = Material.matchMaterial(name);
        return material == null ? fallback : material;
    }

    private void runOnPlayerThread(Player player, Runnable task) {
        if (ServerProject.isFolia()) {
            SchedulerUtils.runEntityTask(UltimateStacker.getInstance(), player, task);
        } else {
            task.run();
        }
    }

    private String formatEntityTypeName(EntityType entityType) {
        String name = entityType.name().toLowerCase(Locale.ROOT).replace("_", " ");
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
