package net.vortexdevelopment.ultimatestacker.api.modules.stack.item;

import net.vortexdevelopment.ultimatestacker.api.common.Module;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;

public interface StackedItemManager extends Module {

    /**
     * Checks if the given item stack can be stacked.
     *
     * @param itemStack The item stack to check.
     * @return True if the item stack can be stacked, false otherwise.
     */
    boolean canStack(ItemStack itemStack);

    /**
     * Retrieves the StackedItem associated with the given item entity.
     *
     * @param item The item entity to check.
     * @return The StackedItem if it is one, or null if the item is not a custom stacked item.
     */
    @Nullable StackedItem getStackedItem(@NotNull Item item);

    /**
     * Creates a stacked item at the specified location with the given amount.
     *
     * @param itemStack The item stack to stack.
     * @param location The location to spawn the stacked item.
     * @param amount The amount to stack.
     * @return The created StackedItem, or null if creation failed.
     */
    @Nullable StackedItem createStackedItem(@NotNull ItemStack itemStack, @NotNull Location location, @NotNull BigInteger amount);

    /**
     * Creates a stacked item from an existing item entity with the given amount.
     *
     * @param item The item entity to stack.
     * @param amount The amount to stack.
     * @return The created StackedItem.
     */
    @NotNull StackedItem createStackedItem(@NotNull Item item, @NotNull BigInteger amount);

    /**
     * Creates a StackedItem from an existing item entity.
     *
     * @param item The item entity to convert.
     * @return The created StackedItem.
     */
    @NotNull StackedItem createStackedItem(@NotNull Item item);

    /**
     * Handles item pickup by an entity.
     *
     * @param livingEntity The LivingEntity picking up the item.
     * @param item The item being picked up.
     */
    void handleItemPickup(@NotNull LivingEntity livingEntity, @NotNull Item item);

    void handleItemPickup(@NotNull Inventory inventory, @NotNull Item item);
}
