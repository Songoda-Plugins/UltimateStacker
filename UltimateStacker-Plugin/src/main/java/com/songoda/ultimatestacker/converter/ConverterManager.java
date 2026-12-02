package com.songoda.ultimatestacker.converter;

import com.songoda.core.SongodaPlugin;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawnerManager;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.di.DependencyContainer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.command.CommandSender;

import java.util.Collection;
import java.util.List;
import java.util.logging.Level;

@Component
public class ConverterManager {

    @Inject
    private StackedSpawnerManager spawnerManager;

    public Collection<StackerConverter> getAvailableConverters() {
        if (SchedulerUtils.isFolia()) {
            return List.of();
        }
        return DependencyContainer.getInstance().collectElements(StackerConverter.class).stream()
                .filter(StackerConverter::isAvailable)
                .toList();
    }

    public StackerConverter getConverter(String name) {
        if (name == null) {
            return null;
        }
        for (StackerConverter converter : getAvailableConverters()) {
            if (converter.getName().equalsIgnoreCase(name)) {
                return converter;
            }
        }
        return null;
    }

    public void convert(String name, CommandSender sender) {
        if (name != null && name.equalsIgnoreCase("UltimateStacker")) {
            Lang.send(sender, "Commands.Convert UltimateStacker Automatic");
            return;
        }

        if (SchedulerUtils.isFolia()) {
            Lang.send(sender, "Commands.Convert Folia Unsupported");
            return;
        }

        StackerConverter converter = getConverter(name);
        if (converter == null) {
            Lang.send(sender, "Commands.Convert Unavailable",
                    new MiniMessagePlaceholder("plugin", name));
            return;
        }

        Lang.send(sender, "Commands.Convert Started",
                new MiniMessagePlaceholder("plugin", converter.getName()));
        SchedulerUtils.runTask(SongodaPlugin.getInstance(), () -> runConversion(converter, sender));
    }

    private void runConversion(StackerConverter converter, CommandSender sender) {
        try {
            List<StackerSnapshot> snapshots = List.copyOf(converter.getSnapshots());
            int converted = 0;
            int skipped = 0;
            for (StackerSnapshot snapshot : snapshots) {
                Location location = snapshot.location();
                if (location == null || location.getWorld() == null
                        || !location.getWorld().isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) {
                    skipped++;
                    continue;
                }
                Block block = location.getBlock();
                if (!(block.getState() instanceof CreatureSpawner creatureSpawner)) {
                    skipped++;
                    continue;
                }
                try {
                    StackedSpawner spawner = spawnerManager.createStackedSpawner(
                            location, creatureSpawner.getSpawnedType(), snapshot.amount());
                    if (spawner != null) {
                        converted++;
                    } else {
                        skipped++;
                    }
                } catch (RuntimeException exception) {
                    skipped++;
                    Bukkit.getLogger().log(Level.WARNING,
                            "[UltimateStacker] Could not import a " + converter.getName()
                                    + " spawner at " + location + ".", exception);
                }
            }
            Lang.send(sender, "Commands.Convert Complete",
                    new MiniMessagePlaceholder("plugin", converter.getName()),
                    new MiniMessagePlaceholder("converted", String.valueOf(converted)),
                    new MiniMessagePlaceholder("skipped", String.valueOf(skipped)));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            Bukkit.getLogger().log(Level.WARNING,
                    "[UltimateStacker] Failed to convert stacked spawners from " + converter.getName() + ".", exception);
            Lang.send(sender, "Commands.Convert Failed",
                    new MiniMessagePlaceholder("plugin", converter.getName()));
        }
    }
}
