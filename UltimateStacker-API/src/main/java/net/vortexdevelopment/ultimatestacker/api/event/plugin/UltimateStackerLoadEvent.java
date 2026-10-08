package net.vortexdevelopment.ultimatestacker.api.event.plugin;

import net.vortexdevelopment.vinject.di.DependencyRepository;
import net.vortexdevelopment.ultimatestacker.api.event.EventBase;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Event fired when UltimateStacker has finished loading.
 */
public class UltimateStackerLoadEvent extends EventBase {

    private static final HandlerList handlers = new HandlerList();

    public UltimateStackerLoadEvent() {
        DependencyRepository.getInstance().getEventManager().emitEvent("ultimatestacker.load");
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
