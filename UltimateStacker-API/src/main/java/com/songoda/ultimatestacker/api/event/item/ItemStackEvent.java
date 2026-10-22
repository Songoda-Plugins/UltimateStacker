package com.songoda.ultimatestacker.api.event.item;

import com.songoda.ultimatestacker.api.event.CancellableEventBase;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItem;
import lombok.Getter;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a dropped item is converted to or updated as a custom stack.
 */
@Getter
public class ItemStackEvent extends CancellableEventBase {

    private static final HandlerList handlers = new HandlerList();


    /**
     * Stack involved in this event.
     */
    @NotNull
    private final StackedItem stackedItem;

    /**
     * Creates an event for the specified item stack.
     *
     * @param stackedItem stack involved in this event
     */
    public ItemStackEvent(@NotNull StackedItem stackedItem) {
        this.stackedItem = stackedItem;
    }

    /**
     * Returns the static handler list for this event type.
     *
     * @return this event type's handler list
     */
    public static @NotNull HandlerList getHandlerList() {
        return handlers;
    }

    /**
     * Sets whether the item stack action should be cancelled.
     *
     * @param cancel {@code true} to cancel the action
     */
    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    /**
     * Returns this event's Bukkit handler list.
     *
     * @return this event's handler list
     */
    @Override
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }
}
