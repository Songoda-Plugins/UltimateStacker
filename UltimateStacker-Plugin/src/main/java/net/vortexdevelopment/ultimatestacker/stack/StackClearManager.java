package net.vortexdevelopment.ultimatestacker.stack;

import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.annotation.lifecycle.PostConstruct;
import com.songoda.core.hooks.internal.ReloadHook;
import net.vortexdevelopment.ultimatestacker.UltimateStacker;
import net.vortexdevelopment.ultimatestacker.api.common.Keys;
import net.vortexdevelopment.ultimatestacker.config.StackerConfig;
import net.vortexdevelopment.ultimatestacker.stack.item.StackedItemImpl;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Zombie;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.concurrent.atomic.AtomicInteger;

@Component
public class StackClearManager implements ReloadHook {

    @Inject
    private StackerConfig config;

    private BukkitTask itemsTask;
    private BukkitTask entitiesTask;

    @PostConstruct
    public void init() {
        startSchedules();
    }

    public void startSchedules() {
        stopSchedules();

        if (config.isRemoveItemsEnabled()) {
            long ticks = parsePeriod(config.getRemoveItemsPeriod());
            if (ticks > 0) {
                itemsTask = Bukkit.getScheduler().runTaskTimer(UltimateStacker.getInstance(), () -> {
                    int count = killItems(Bukkit.getConsoleSender());
                    if (config.isRemoveItemsLog() && count > 0) {
                        UltimateStacker.getInstance().getLogger().info("Removed " + count + " stacked items from the world (Scheduled).");
                    }
                }, ticks, ticks);
            }
        }

        if (config.isRemoveEntitiesEnabled()) {
            long ticks = parsePeriod(config.getRemoveEntitiesPeriod());
            if (ticks > 0) {
                entitiesTask = Bukkit.getScheduler().runTaskTimer(UltimateStacker.getInstance(), () -> {
                    int count = killEntities(Bukkit.getConsoleSender());
                    if (config.isRemoveEntitiesLog() && count > 0) {
                        UltimateStacker.getInstance().getLogger().info("Removed " + count + " stacked entities from the world (Scheduled).");
                    }
                }, ticks, ticks);
            }
        }
    }

    public void stopSchedules() {
        if (itemsTask != null) {
            itemsTask.cancel();
            itemsTask = null;
        }
        if (entitiesTask != null) {
            entitiesTask.cancel();
            entitiesTask = null;
        }
    }

    public int killItems(CommandSender sender) {
        AtomicInteger count = new AtomicInteger();
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity instanceof Item item) {
                    if (item.getPersistentDataContainer().has(StackedItemImpl.STACK_AMOUNT_KEY, PersistentDataType.STRING)) {
                        entity.remove();
                        count.getAndIncrement();
                    }
                }
            }
        }
        return count.get();
    }

    public int killEntities(CommandSender sender) {
        AtomicInteger count = new AtomicInteger();
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity.getPersistentDataContainer().has(Keys.STACK_AMOUNT, PersistentDataType.STRING)) {
                    entity.remove();
                    count.getAndIncrement();
                }
            }
        }
        return count.get();
    }

    private long parsePeriod(String period) {
        if (period == null || period.isEmpty()) return -1;
        try {
            char unit = period.charAt(period.length() - 1);
            String valueStr = period.substring(0, period.length() - 1);
            long value = Long.parseLong(valueStr);

            return switch (Character.toLowerCase(unit)) {
                case 's' -> value * 20L;
                case 'm' -> value * 20L * 60L;
                case 'h' -> value * 20L * 3600L;
                case 'd' -> value * 20L * 86400L;
                default ->
                    // If no unit, assume ticks? Or assume minutes as default?
                    // Let's assume the whole string is ticks if no unit is recognized and it's all digits.
                    Long.parseLong(period);
            };
        } catch (Exception e) {
            return -1;
        }
    }

    @Override
    public void onReload() {
        startSchedules();
    }
}
