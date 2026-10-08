package net.vortexdevelopment.ultimatestacker.api.event;

import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

public abstract class CancellableEventBase extends EventBase implements Cancellable {


    protected boolean cancelled = false;


    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    public abstract void setCancelled(boolean cancel);
}
