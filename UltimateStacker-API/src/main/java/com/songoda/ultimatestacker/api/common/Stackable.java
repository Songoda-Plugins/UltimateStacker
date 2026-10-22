package com.songoda.ultimatestacker.api.common;

import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;

/**
 * Common contract for stack objects whose amount can exceed Bukkit's integer item limits.
 * Amounts use {@link BigInteger} to support large mob and spawner stacks.
 *
 * <p>Stack objects are mutable views and are not guaranteed to be thread-safe. On Folia, callers
 * must use a stack only on the owning region of its entity or location. A returned {@link Location}
 * is a value snapshot; it does not grant ownership of the referenced world or chunk.</p>
 */
public interface Stackable {

    /**
     * Returns the current location of this stack.
     *
     * @return the stack location
     */
    @NotNull Location getLocation();

    /**
     * Returns the number of entries represented by this stack.
     *
     * @return the number of entries represented by the stack
     */
    @NotNull BigInteger getAmount();

    /**
     * Replaces the number of entries represented by this stack.
     *
     * @param amount the new stack amount
     */
    void setAmount(@NotNull BigInteger amount);

    /**
     * Adds the specified amount to this stack.
     *
     * @param amountToAdd the amount to add
     */
    void addAmount(@NotNull BigInteger amountToAdd);

    /**
     * Removes the specified amount from this stack.
     *
     * @param amountToRemove the amount to remove
     */
    void removeAmount(@NotNull BigInteger amountToRemove);

}
