package com.songoda.ultimatestacker.api.event.block;

import com.songoda.ultimatestacker.api.event.CancellableEventBase;
import com.songoda.ultimatestacker.api.modules.stack.block.StackedBlock;
import lombok.Getter;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a block stack is created or updated.
 */
@Getter
public class BlockStackEvent extends CancellableEventBase {

    private static final HandlerList handlers = new HandlerList();

    /**
     * Stack involved in this event.
     */
    @NotNull
    private final StackedBlock stackedBlock;

    /**
     * Creates an event for the specified block stack.
     *
     * @param stackedBlock stack involved in this event
     */
    public BlockStackEvent(@NotNull StackedBlock stackedBlock) {
        this.stackedBlock = stackedBlock;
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
}
