package com.songoda.ultimatestacker.api.event.plugin;

import com.songoda.ultimatestacker.api.event.EventBase;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Event fired when UltimateStacker has finished loading.
 */
public class UltimateStackerLoadEvent extends EventBase {

    private static final HandlerList handlers = new HandlerList();

    /**
     * Creates the event.
     */
    public UltimateStackerLoadEvent() {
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
