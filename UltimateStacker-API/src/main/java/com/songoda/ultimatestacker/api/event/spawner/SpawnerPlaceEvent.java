package com.songoda.ultimatestacker.api.event.spawner;

import com.songoda.ultimatestacker.api.event.CancellableEventBase;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import lombok.Getter;
import org.bukkit.event.HandlerList;
import org.bukkit.event.block.BlockPlaceEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a spawner stack is created from a Bukkit placement event.
 */
@Getter
public class SpawnerPlaceEvent extends CancellableEventBase {

    private static final HandlerList handlers = new HandlerList();

    /**
     * Bukkit event wrapped by this API event.
     */
    @NotNull
    private final BlockPlaceEvent originalEvent;
    /**
     * Stack created by the placement.
     */
    @NotNull
    private final StackedSpawner spawner;

    /**
     * Creates an event that wraps a Bukkit spawner placement.
     *
     * @param originalEvent placement event being wrapped
     * @param spawner       stack created by the placement
     */
    public SpawnerPlaceEvent(@NotNull BlockPlaceEvent originalEvent, @NotNull StackedSpawner spawner) {
        this.originalEvent = originalEvent;
        this.spawner = spawner;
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
     */
    @Override
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }

    /**
     * Sets the cancellation state and propagates cancellation to the wrapped event.
     *
     * @param cancel {@code true} to cancel the placement
     */
    @Override
    public void setCancelled(boolean cancel) {
        originalEvent.setCancelled(cancel);
        super.setCancelled(cancel);
    }
}
