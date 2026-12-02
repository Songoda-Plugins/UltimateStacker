package com.songoda.ultimatestacker.converter.impl;

import com.songoda.ultimatestacker.converter.ConverterReflection;
import com.songoda.ultimatestacker.converter.StackerConverter;
import com.songoda.ultimatestacker.converter.StackerSnapshot;
import net.vortexdevelopment.vinject.annotation.component.Element;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Element
public class WildStackerConverter implements StackerConverter {

    @Override
    public String getName() {
        return "WildStacker";
    }

    @Override
    public boolean isAvailable() {
        return ConverterReflection.getPlugin(getName()) != null;
    }

    @Override
    public Collection<StackerSnapshot> getSnapshots() throws ReflectiveOperationException {
        Plugin plugin = ConverterReflection.getPlugin(getName());
        if (plugin == null) {
            return List.of();
        }

        Class<?> apiClass = ConverterReflection.loadClass(plugin,"com.bgsoftware.wildstacker.api.WildStackerAPI");
        Object wildStacker = ConverterReflection.invokeStatic(apiClass, "getWildStacker", new Class<?>[0]);
        Object systemManager = ConverterReflection.invoke(wildStacker, "getSystemManager");
        Object stackedSpawners = ConverterReflection.invoke(systemManager, "getStackedSpawners");
        Collection<StackerSnapshot> snapshots = new ArrayList<>();
        for (Object spawner : ConverterReflection.values(stackedSpawners)) {
            Location location = ConverterReflection.location(spawner);
            BigInteger amount = ConverterReflection.amount(ConverterReflection.invoke(spawner, "getStackAmount"));
            if (amount != null && amount.signum() > 0) {
                snapshots.add(new StackerSnapshot(location, amount));
            }
        }
        return snapshots;
    }
}
