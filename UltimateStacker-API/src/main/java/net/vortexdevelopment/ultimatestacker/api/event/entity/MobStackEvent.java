package net.vortexdevelopment.ultimatestacker.api.event.entity;

import lombok.Getter;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.entity.StackedEntity;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

@Getter
public class MobStackEvent extends Event implements Cancellable {

    private static final HandlerList handlers = new HandlerList();

    private final StackedEntity stackedEntity;
    private boolean cancelled = false;

    public MobStackEvent(StackedEntity stackedEntity) {
        this.stackedEntity = stackedEntity;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }
}
