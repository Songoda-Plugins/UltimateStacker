package net.vortexdevelopment.ultimatestacker.api.event.block;

import lombok.Getter;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.block.StackedBlock;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

@Getter
public class BlockStackEvent extends Event implements Cancellable {

    private static final HandlerList handlers = new HandlerList();

    private final StackedBlock stackedBlock;
    private boolean cancelled = false;

    public BlockStackEvent(StackedBlock stackedBlock) {
        this.stackedBlock = stackedBlock;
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
