package com.songoda.ultimatestacker.api.event;

import org.bukkit.event.Cancellable;

/**
 * Base class for UltimateStacker events whose listeners can cancel the action.
 */
public abstract class CancellableEventBase extends EventBase implements Cancellable {


    /**
     * Whether this event has been cancelled.
     */
    protected boolean cancelled = false;

    /**
     * Creates a cancellable UltimateStacker event.
     */
    public CancellableEventBase() {
    }

    /**
     * Returns whether the event has been cancelled.
     *
     * @return {@code true} if cancelled
     */
    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    /**
     * Updates the cancelled state of the event.
     *
     * @param cancel {@code true} to cancel the event
     */
    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }
}
