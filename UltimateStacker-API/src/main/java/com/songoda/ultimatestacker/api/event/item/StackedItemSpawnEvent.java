package com.songoda.ultimatestacker.api.event.item;

import lombok.Getter;
import lombok.Setter;
import com.songoda.ultimatestacker.api.event.CancellableEventBase;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItem;
import org.bukkit.event.entity.ItemSpawnEvent;

@Getter
@Setter
public class StackedItemSpawnEvent extends CancellableEventBase {

    private final ItemSpawnEvent bukkitItemSpawnEvent;
    private StackedItem stackedItem;

    public StackedItemSpawnEvent(ItemSpawnEvent bukkitItemSpawnEvent, StackedItem stackedItem) {
        this.bukkitItemSpawnEvent = bukkitItemSpawnEvent;
        this.stackedItem = stackedItem;
    }

    @Override
    public void setCancelled(boolean cancel) {
        bukkitItemSpawnEvent.setCancelled(cancel);
        this.cancelled = cancel;
    }
}
