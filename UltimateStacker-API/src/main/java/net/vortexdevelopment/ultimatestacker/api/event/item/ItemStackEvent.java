package net.vortexdevelopment.ultimatestacker.api.event.item;

import lombok.Getter;
import net.vortexdevelopment.ultimatestacker.api.event.CancellableEventBase;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.item.StackedItem;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

@Getter
public class ItemStackEvent extends CancellableEventBase {


    private final StackedItem stackedItem;

    public ItemStackEvent(StackedItem stackedItem) {
        this.stackedItem = stackedItem;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }
}
