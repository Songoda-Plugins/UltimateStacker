package com.songoda.ultimatestacker.api.modules.stack.item;

import com.songoda.ultimatestacker.api.common.Module;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;

/**
 * Service for creating, querying, and picking up custom stacks of dropped items.
 *
 * <p>Methods that access Bukkit entities, locations, or inventories are synchronous and must be
 * called from the Paper main thread or the Folia region that owns every referenced object. This
 * service does not schedule cross-region calls. Operations that cannot establish safe ownership
 * are rejected.</p>
 */
public interface StackedItemManager extends Module {

    /**
     * Checks whether the item stack can be added to an item stack.
     *
     * @param itemStack item stack to check, or {@code null}
     * @return {@code true} if this item stack is eligible for stacking
     */
    boolean canStack(@Nullable ItemStack itemStack);

    /**
     * Retrieves the {@link StackedItem} associated with the given item entity.
     *
     * @param item item entity to query
     * @return its stack wrapper, or {@code null} if the entity is not a custom stack or is not
     * owned by the current region
     */
    @Nullable StackedItem getStackedItem(@NotNull Item item);

    /**
     * Creates a stacked item at the specified location with the given amount.
     *
     * @param itemStack item representation to spawn
     * @param location  location where the item entity should be created
     * @param amount    total amount represented by the new stack
     * @return the created stack, or {@code null} if the item is invalid, the current region does
     * not own the location, or creation fails
     */
    @Nullable StackedItem createStackedItem(@NotNull ItemStack itemStack, @NotNull Location location, @NotNull BigInteger amount);

    /**
     * Creates a stacked item from an existing item entity with the given amount.
     *
     * @param item   existing item entity to convert
     * @param amount total amount represented by the stack
     * @return the created stack
     * @throws IllegalStateException if the current region does not own the item
     */
    @NotNull StackedItem createStackedItem(@NotNull Item item, @NotNull BigInteger amount);

    /**
     * Creates a {@link StackedItem} from an existing item entity.
     *
     * @param item existing item entity to convert
     * @return the created stack
     * @throws IllegalStateException if the current region does not own the item
     */
    @NotNull StackedItem createStackedItem(@NotNull Item item);

    /**
     * Handles item pickup by an entity.
     *
     * @param livingEntity entity attempting to pick up the item
     * @param item         item entity being picked up
     * @apiNote The method does nothing unless the current region owns both entities and, when
     * applicable, the receiver inventory.
     */
    void handleItemPickup(@NotNull LivingEntity livingEntity, @NotNull Item item);

    /**
     * Inserts as much of the item stack as possible into an inventory and updates the entity.
     *
     * @param inventory inventory attempting to receive the item
     * @param item      item entity being picked up
     * @apiNote The method does nothing unless the current region owns the item and the inventory's
     * entity, block, or location owner can be established.
     */
    void handleItemPickup(@NotNull Inventory inventory, @NotNull Item item);
}
