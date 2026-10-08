package net.vortexdevelopment.ultimatestacker.api.common;

import java.math.BigInteger;

public interface Stackable {

    /**
     * Gets the amount of items in the stack.
     *
     * @return The amount of items in the stack.
     */
    BigInteger getAmount();

    /**
     * Sets the amount of items in the stack.
     *
     * @param amount The amount of items to set.
     */
    void setAmount(BigInteger amount);

    /**
     * Adds the given amount to the stack.
     *
     * @param amountToAdd The amount to add.
     */
    void addAmount(BigInteger amountToAdd);

    /**
     * Removes the given amount from the stack.
     *
     * @param amountToRemove The amount to remove.
     */
    void removeAmount(BigInteger amountToRemove);

}
