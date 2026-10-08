package net.vortexdevelopment.ultimatestacker.converter.impl;

import net.vortexdevelopment.vinject.annotation.DependsOn;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Element;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import net.vortexdevelopment.ultimatestacker.api.UltimateStackerApi;
import net.vortexdevelopment.ultimatestacker.converter.StackerConverter;
import net.vortexdevelopment.ultimatestacker.repository.SpawnerRepository;
import net.vortexdevelopment.ultimatestacker.stack.spawner.StackedSpawnerImpl;
import org.bukkit.Location;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.command.CommandSender;

import java.math.BigInteger;
import java.util.Collection;

@Element
@DependsOn(com.songoda.ultimatestacker.api.UltimateStackerApi.class)
public class UltimateStackerConverter extends StackerConverter {

    @Inject
    private SpawnerRepository spawnerRepository;

    @Override
    public String getName() {
        return "UltimateStacker";
    }

    @Override
    public void convert(CommandSender sender) {
        if (!org.bukkit.Bukkit.getPluginManager().isPluginEnabled("UltimateStacker")) {
            Lang.send(sender, "General.Prefix", new MiniMessagePlaceholder("message", "<red>UltimateStacker is not enabled!</red>"));
            return;
        }

        int converted = 0;
        try {
            Class<?> apiClass = Class.forName("com.songoda.ultimatestacker.api.UltimateStackerApi");
            Object stackManager = apiClass.getMethod("getSpawnerStackManager").invoke(null);
            Object stackValues = stackManager.getClass().getMethod("getStacks").invoke(stackManager);
            if (stackValues instanceof Collection<?> stacks) {
                for (Object stack : stacks) {
                    Location loc = (Location) stack.getClass().getMethod("getLocation").invoke(stack);

                    boolean wasLoaded = loc.getChunk().isLoaded();
                    if (!wasLoaded) {
                        loc.getChunk().load();
                    }

                    BlockState state = loc.getBlock().getState();
                    if (state instanceof CreatureSpawner) {
                        CreatureSpawner spawner = (CreatureSpawner) state;
                        int amount = (int) stack.getClass().getMethod("getAmount").invoke(stack);

                        StackedSpawnerImpl stackedSpawner = new StackedSpawnerImpl();
                        stackedSpawner.setLocation(loc);
                        stackedSpawner.setAmount(BigInteger.valueOf(amount));
                        stackedSpawner.setEntityType(spawner.getSpawnedType());
                        stackedSpawner.setPersistentEntityType(spawner.getSpawnedType().name());

                        spawnerRepository.save(stackedSpawner);
                        converted++;
                    }

                    if (!wasLoaded) {
                        loc.getChunk().unload();
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not read the UltimateStacker legacy API", e);
        }

        // Reload cache
        if (UltimateStackerApi.getSpawnerManager() instanceof net.vortexdevelopment.ultimatestacker.stack.spawner.StackedSpawnerManagerImpl impl) {
            impl.loadCache();
        }

        sender.sendMessage("§aConverted " + converted + " spawners from UltimateStacker!");
    }
}
