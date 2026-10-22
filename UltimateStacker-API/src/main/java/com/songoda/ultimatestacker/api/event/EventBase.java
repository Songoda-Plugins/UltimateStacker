package com.songoda.ultimatestacker.api.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Base class for UltimateStacker events with the Bukkit handler-list contract.
 */
public abstract class EventBase extends Event {

    /**
     * Creates an UltimateStacker event.
     */
    public EventBase() {
    }

    /**
     * Returns the handler list used to register listeners for this event type.
     */
    @Override
    public abstract @NotNull HandlerList getHandlers();
}
