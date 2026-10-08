package com.songoda.ultimatestacker.converter.impl;

import com.bgsoftware.wildstacker.api.WildStackerAPI;
import com.bgsoftware.wildstacker.api.objects.StackedSpawner;
import net.vortexdevelopment.vinject.annotation.DependsOn;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Element;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.api.UltimateStackerApi;
import com.songoda.ultimatestacker.converter.StackerConverter;
import com.songoda.ultimatestacker.repository.SpawnerRepository;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerImpl;
import org.bukkit.Location;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.command.CommandSender;

import java.math.BigInteger;

@Element
@DependsOn(WildStackerAPI.class)
public class WildStackerConverter extends StackerConverter {

    @Inject
    private SpawnerRepository spawnerRepository;

    @Override
    public String getName() {
        return "WildStacker";
    }

    @Override
    public void convert(CommandSender sender) {
        if (!org.bukkit.Bukkit.getPluginManager().isPluginEnabled("WildStacker")) {
            Lang.send(sender, "General.Prefix", new MiniMessagePlaceholder("message", "<red>WildStacker is not enabled!</red>"));
            return;
        }

        int converted = 0;
        for (StackedSpawner spawner : WildStackerAPI.getWildStacker().getSystemManager().getStackedSpawners()) {
            Location loc = spawner.getLocation();

            boolean wasLoaded = loc.getChunk().isLoaded();
            if (!wasLoaded) {
                loc.getChunk().load();
            }

            BlockState state = loc.getBlock().getState();
            if (state instanceof CreatureSpawner) {
                CreatureSpawner creatureSpawner = (CreatureSpawner) state;
                int amount = WildStackerAPI.getSpawnersAmount(creatureSpawner);

                StackedSpawnerImpl vortexSpawner = new StackedSpawnerImpl();
                vortexSpawner.setLocation(loc);
                vortexSpawner.setAmount(BigInteger.valueOf(amount));
                vortexSpawner.setEntityType(creatureSpawner.getSpawnedType());
                vortexSpawner.setPersistentEntityType(creatureSpawner.getSpawnedType().name());

                spawnerRepository.save(vortexSpawner);
                converted++;
            }

            if (!wasLoaded) {
                loc.getChunk().unload();
            }
        }

        // Reload cache
        if (UltimateStackerApi.getSpawnerManager() instanceof com.songoda.ultimatestacker.stack.spawner.StackedSpawnerManagerImpl impl) {
            impl.loadCache();
        }

        sender.sendMessage("§aConverted " + converted + " spawners from WildStacker!");
    }
}
