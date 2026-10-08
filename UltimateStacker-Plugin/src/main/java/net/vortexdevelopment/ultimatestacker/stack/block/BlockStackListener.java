package net.vortexdevelopment.ultimatestacker.stack.block;

import net.vortexdevelopment.vinject.annotation.Conditional;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConditional;
import net.vortexdevelopment.ultimatestacker.config.BlockConfig;
import com.songoda.core.vinject.annotation.RegisterListener;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.math.BigInteger;

@RegisterListener
public class BlockStackListener implements Listener {

    @Inject
    private BlockConfig blockConfig;

    @Inject
    private StackedBlockManagerImpl stackedBlockManagerImpl;

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!blockConfig.isEnabled()) {
            return;
        }

        Block block = event.getBlock();
        Location location = block.getLocation();

        // Check if it's a stacked block
        StackedBlockImpl stackedBlock = stackedBlockManagerImpl.getStackedBlock(location);
        if (stackedBlock == null) {
            return;
        }

        // Handle sneak break
        if (event.getPlayer().isSneaking()) {
            event.setCancelled(true);
            stackedBlockManagerImpl.handleSneakBreak(event.getPlayer(), block);
            return;
        }

        // Normal break - remove one from stack
        if (stackedBlock.getAmount().compareTo(BigInteger.ONE) > 0) {
            event.setCancelled(true);
            stackedBlock.removeAmount(BigInteger.ONE);
            
            // Save the updated amount and update hologram
            stackedBlockManagerImpl.saveAndUpdateHologram(stackedBlock);

            // Drop one block
            block.getWorld().dropItemNaturally(block.getLocation(), new ItemStack(block.getType(), 1));
        } else {
            // Last block, remove stack
            stackedBlockManagerImpl.removeStack(location);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!blockConfig.isEnabled()) {
            return;
        }

        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }

        ItemStack itemInHand = event.getItem();
        if (itemInHand == null) {
            return;
        }

        stackedBlockManagerImpl.handleRightClickStack(event.getPlayer(), block, itemInHand);
    }

}

