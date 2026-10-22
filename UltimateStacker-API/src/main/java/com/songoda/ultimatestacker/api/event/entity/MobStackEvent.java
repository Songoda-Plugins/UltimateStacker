package com.songoda.ultimatestacker.api.event.entity;

import com.songoda.ultimatestacker.api.event.CancellableEventBase;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntity;
import lombok.Getter;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired before one living entity stack is merged into another.
 * <p>
 * The event exposes the target stack before its amount changes. Cancelling the event prevents the merge.
 */
@Getter
public class MobStackEvent extends CancellableEventBase {

    private static final HandlerList handlers = new HandlerList();

    /**
     * Target stack that would receive the source stack's entities. When the target is not yet stacked, this represents
     * its single host entity.
     */
    @NotNull
    private final StackedEntity stackedEntity;

    /**
     * Creates an event for a prospective merge into the specified target stack.
     *
     * @param stackedEntity target stack that would receive the source entities
     */
    public MobStackEvent(@NotNull StackedEntity stackedEntity) {
        this.stackedEntity = stackedEntity;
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
