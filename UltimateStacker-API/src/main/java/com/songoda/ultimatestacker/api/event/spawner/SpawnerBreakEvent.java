package com.songoda.ultimatestacker.api.event.spawner;

import com.songoda.ultimatestacker.api.event.CancellableEventBase;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import lombok.Getter;
import org.bukkit.event.HandlerList;
import org.bukkit.event.block.BlockBreakEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a tracked spawner stack is broken.
 */
@Getter
public class SpawnerBreakEvent extends CancellableEventBase {

    private static final HandlerList handlers = new HandlerList();

    /**
     * Bukkit event wrapped by this API event.
     */
    @NotNull
    private final BlockBreakEvent originalEvent;
    /**
     * Spawner stack being broken.
     */
    @NotNull
    private final StackedSpawner spawner;

    /**
     * Creates an event that wraps a Bukkit spawner break.
     *
     * @param originalEvent break event being wrapped
     * @param spawner       stack being broken
     */
    public SpawnerBreakEvent(@NotNull BlockBreakEvent originalEvent, @NotNull StackedSpawner spawner) {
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
     * @param cancel {@code true} to cancel the break
     */
    @Override
    public void setCancelled(boolean cancel) {
        originalEvent.setCancelled(cancel);
        super.setCancelled(cancel);
    }
}
