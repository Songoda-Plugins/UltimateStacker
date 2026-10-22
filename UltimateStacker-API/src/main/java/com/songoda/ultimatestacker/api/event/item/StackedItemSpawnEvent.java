package com.songoda.ultimatestacker.api.event.item;

import com.songoda.ultimatestacker.api.event.CancellableEventBase;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItem;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a Bukkit item entity representing a custom stack is spawned.
 */
@Getter
@Setter
public class StackedItemSpawnEvent extends CancellableEventBase {

    private static final HandlerList handlers = new HandlerList();

    /**
     * Bukkit item spawn event wrapped by this API event.
     */
    @NotNull
    private final ItemSpawnEvent bukkitItemSpawnEvent;

    /**
     * Stack represented by the item entity being spawned.
     */
    @NotNull
    private StackedItem stackedItem;

    /**
     * Creates an event for a stacked item spawn.
     *
     * @param bukkitItemSpawnEvent underlying Bukkit spawn event
     * @param stackedItem          custom stack represented by the spawned entity
     */
    public StackedItemSpawnEvent(@NotNull ItemSpawnEvent bukkitItemSpawnEvent, @NotNull StackedItem stackedItem) {
        this.bukkitItemSpawnEvent = bukkitItemSpawnEvent;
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
     * Returns this event's Bukkit handler list.
     *
     * @return this event's handler list
     */
    @Override
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }

    /**
     * Sets cancellation on both this event and the underlying Bukkit event.
     *
     * @param cancel {@code true} to cancel the spawn
     */
    @Override
    public void setCancelled(boolean cancel) {
        bukkitItemSpawnEvent.setCancelled(cancel);
        this.cancelled = cancel;
    }
}
