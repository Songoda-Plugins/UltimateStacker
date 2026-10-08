package net.vortexdevelopment.ultimatestacker.api.event.spawner;

import lombok.Getter;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.event.block.BlockBreakEvent;
import org.jetbrains.annotations.NotNull;

@Getter
public class SpawnerBreakEvent extends Event implements Cancellable {

    private static final HandlerList handlers = new HandlerList();

    private final BlockBreakEvent originalEvent;
    private boolean cancelled = false;

    private final StackedSpawner spawner;

    public SpawnerBreakEvent(BlockBreakEvent originalEvent, StackedSpawner spawner) {
        this.originalEvent = originalEvent;
        this.spawner = spawner;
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
        originalEvent.setCancelled(true);
        this.cancelled = cancel;
    }
}
