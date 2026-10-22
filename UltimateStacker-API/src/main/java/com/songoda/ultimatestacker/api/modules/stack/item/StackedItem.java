package com.songoda.ultimatestacker.api.modules.stack.item;

import com.songoda.ultimatestacker.api.common.Stackable;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;

/**
 * Represents a dropped item entity whose amount is tracked independently of Bukkit's item amount.
 * <p>
 * On Folia, this is a region-affine view of a live item entity. Methods that access the item or persist stack changes
 * must be called from that item's owning region. Do not retain the returned Bukkit entity and access it from another
 * region or the global scheduler.
 */
public interface StackedItem extends Stackable {

    /**
     * Gets the underlying Bukkit Item entity.
     *
     * @return The Bukkit Item entity.
     */
    @NotNull Item getItem();

    /**
     * Gets the vanilla maximum stack size for the item type.
     *
     * @return The maximum stack size.
     */
    @NotNull BigInteger getMaxStackSize();

    /**
     * Gets a cloned ItemStack representation of the stacked item with one amount.
     *
     * @return The ItemStack of the stacked item.
     */
    @NotNull ItemStack getItemStack();

    /**
     * Takes one item from the stack and returns it as an ItemStack.
     *
     * @return The ItemStack of the taken item.
     */
    @NotNull ItemStack takeOne();

    /**
     * Takes a full stack of items from the stack and returns it as an ItemStack.
     * (Uses the max stack size of the item type)
     *
     * @return The ItemStack of the taken item.
     */
    @NotNull ItemStack takeOneStack();
}
