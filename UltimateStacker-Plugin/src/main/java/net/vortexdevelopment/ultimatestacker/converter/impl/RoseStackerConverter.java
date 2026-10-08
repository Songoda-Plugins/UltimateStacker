package net.vortexdevelopment.ultimatestacker.converter.impl;

import dev.rosewood.rosestacker.api.RoseStackerAPI;
import dev.rosewood.rosestacker.stack.StackedSpawner;
import net.vortexdevelopment.vinject.annotation.DependsOn;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Element;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import net.vortexdevelopment.ultimatestacker.api.UltimateStackerApi;
import net.vortexdevelopment.ultimatestacker.converter.StackerConverter;
import net.vortexdevelopment.ultimatestacker.repository.SpawnerRepository;
import net.vortexdevelopment.ultimatestacker.stack.spawner.StackedSpawnerImpl;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.command.CommandSender;

import java.math.BigInteger;
import java.util.Map;

@Element
@DependsOn(RoseStackerAPI.class)
public class RoseStackerConverter extends StackerConverter {

    @Inject
    private SpawnerRepository spawnerRepository;

    @Override
    public String getName() {
        return "RoseStacker";
    }

    @Override
    public void convert(CommandSender sender) {
        if (!Bukkit.getPluginManager().isPluginEnabled("RoseStacker")) {
            Lang.send(sender, "General.Prefix", new MiniMessagePlaceholder("message", "<red>RoseStacker is not enabled!</red>"));
            return;
        }

        int converted = 0;
        RoseStackerAPI api = RoseStackerAPI.getInstance();

        for (World world : Bukkit.getWorlds()) {
            Map<org.bukkit.block.Block, StackedSpawner> spawners = dev.rosewood.rosestacker.RoseStacker.getInstance().getManager(dev.rosewood.rosestacker.manager.StackManager.class).getStackingThread(world).getStackedSpawners();
            
            for (Map.Entry<org.bukkit.block.Block, StackedSpawner> entry : spawners.entrySet()) {
                StackedSpawner stack = entry.getValue();
                Location loc = stack.getLocation();

                boolean wasLoaded = loc.getChunk().isLoaded();
                if (!wasLoaded) {
                    loc.getChunk().load();
                }

                BlockState state = loc.getBlock().getState();
                if (state instanceof CreatureSpawner) {
                    CreatureSpawner spawner = (CreatureSpawner) state;

                    StackedSpawnerImpl vortexSpawner = new StackedSpawnerImpl();
                    vortexSpawner.setLocation(loc);
                    vortexSpawner.setAmount(BigInteger.valueOf(stack.getStackSize()));
                    vortexSpawner.setEntityType(spawner.getSpawnedType());
                    vortexSpawner.setPersistentEntityType(spawner.getSpawnedType().name());

                    spawnerRepository.save(vortexSpawner);
                    converted++;
                }

                if (!wasLoaded) {
                    loc.getChunk().unload();
                }
            }
        }

        // Reload cache
        if (UltimateStackerApi.getSpawnerManager() instanceof net.vortexdevelopment.ultimatestacker.stack.spawner.StackedSpawnerManagerImpl impl) {
            impl.loadCache();
        }

        sender.sendMessage("§aConverted " + converted + " spawners from RoseStacker!");
    }
}
