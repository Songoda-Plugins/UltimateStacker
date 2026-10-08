package net.vortexdevelopment.ultimatestacker.stack.block;

import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.annotation.lifecycle.PostConstruct;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.hologram.Hologram;
import com.songoda.core.text.hologram.HologramManager;
import com.songoda.core.text.lang.Lang;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.block.StackedBlock;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.block.StackedBlockManager;
import net.vortexdevelopment.ultimatestacker.api.event.block.BlockStackEvent;
import net.vortexdevelopment.ultimatestacker.config.BlockConfig;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.ultimatestacker.repository.StackedBlockRepository;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class StackedBlockManagerImpl implements StackedBlockManager {

    @Inject
    private BlockConfig blockConfig;

    @Inject
    private StackedBlockRepository blockRepository;

    private final Map<Location, StackedBlockImpl> stackedBlocks = new HashMap<>();

    @PostConstruct
    private void init() {
        // Load existing stacked blocks from repository
        net.vortexdevelopment.ultimatestacker.api.common.CleanupAction action = blockConfig.getCleanupAction();

        for (StackedBlockImpl stackedBlock : blockRepository.findAll()) {
            if (stackedBlock.getLocation() != null) {
                Block block = stackedBlock.getLocation().getBlock();
                boolean isValid = block.getType().name().equals(stackedBlock.getMaterial());

                if (!isValid) {
                    handleInvalidBlock(stackedBlock, action);
                    continue;
                }

                stackedBlocks.put(stackedBlock.getLocation(), stackedBlock);

                // Create hologram if enabled
                if (blockConfig.isHologramEnabled()) {
                    createHologram(stackedBlock);
                }
            }
        }
    }

    private void handleInvalidBlock(StackedBlockImpl stackedBlock, net.vortexdevelopment.ultimatestacker.api.common.CleanupAction action) {
        String locStr = stackedBlock.getLocation().getWorld().getName() + ", " + stackedBlock.getLocation().getBlockX() + ", " + stackedBlock.getLocation().getBlockY() + ", " + stackedBlock.getLocation().getBlockZ();
        String typeInfo = stackedBlock.getMaterial();

        switch (action) {
            case WARN:
                org.bukkit.Bukkit.getLogger().warning("[UltimateStacker] Invalid stacked block found at " + locStr + " (Type: " + typeInfo + ", Amount: " + stackedBlock.getAmount() + "). Skipping...");
                break;
            case REMOVE:
                org.bukkit.Bukkit.getLogger().info("[UltimateStacker] Removing invalid stacked block from database: " + locStr + " (Type: " + typeInfo + ", Amount: " + stackedBlock.getAmount() + ")");
                blockRepository.delete(stackedBlock);
                break;
            case SKIP:
            default:
                // Do nothing, just don't add to cache
                break;
        }
    }

    public boolean canStack(Material material) {
        if (!blockConfig.isEnabled()) {
            return false;
        }

        if (blockConfig.getAllowedBlocks().isEmpty()) {
            return true;
        }

        return blockConfig.getAllowedBlocks().contains(material.name());
    }

    public StackedBlockImpl getStackedBlock(Location location) {
        return stackedBlocks.get(location);
    }

    @Override
    public java.util.Collection<StackedBlock> getStackedBlocksInChunk(
            String worldName,
            int chunkX,
            int chunkZ
    ) {
        return List.copyOf(stackedBlocks.values().stream()
                .filter(stack -> stack.getLocation() != null
                        && stack.getLocation().getWorld() != null
                        && stack.getLocation().getWorld().getName().equals(worldName)
                        && Math.floorDiv(stack.getLocation().getBlockX(), 16) == chunkX
                        && Math.floorDiv(stack.getLocation().getBlockZ(), 16) == chunkZ)
                .toList());
    }

    public StackedBlockImpl createStack(Location location, Material material, BigInteger amount) {
        StackedBlockImpl stackedBlock = new StackedBlockImpl(location, material, amount);
        if (!fireStackEvent(stackedBlock)) {
            return null;
        }
        blockRepository.save(stackedBlock);
        stackedBlocks.put(location, stackedBlock);

        // Create hologram
        if (blockConfig.isHologramEnabled()) {
            createHologram(stackedBlock);
        }

        return stackedBlock;
    }

    public void removeStack(Location location) {
        StackedBlockImpl stackedBlock = stackedBlocks.remove(location);
        if (stackedBlock != null) {
            if (!fireStackEvent(stackedBlock)) {
                stackedBlocks.put(location, stackedBlock);
                return;
            }
            // Remove hologram if enabled
            if (blockConfig.isHologramEnabled() && stackedBlock.getHologram() != null) {
                HologramManager.removeHologram(stackedBlock.getHologram());
            }
            // Delete from repository
            blockRepository.delete(stackedBlock);
        }
    }

    private void mergeStack(Location location, Material material, BigInteger amount) {
        StackedBlockImpl stackedBlock = getStackedBlock(location);
        if (stackedBlock != null) {
            if (!fireStackEvent(stackedBlock)) {
                return;
            }
            stackedBlock.addAmount(amount);
            saveAndUpdateHologram(stackedBlock);
        }
    }

    private boolean fireStackEvent(StackedBlockImpl stackedBlock) {
        BlockStackEvent event = new BlockStackEvent(stackedBlock);
        org.bukkit.Bukkit.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    void saveAndUpdateHologram(StackedBlockImpl stackedBlock) {
        blockRepository.save(stackedBlock);

        // Update hologram if enabled
        if (blockConfig.isHologramEnabled()) {
            updateHologram(stackedBlock);
        }
    }

    public void handleRightClickStack(Player player, Block block, ItemStack itemInHand) {

        Material blockMaterial = block.getType();

        if (itemInHand == null || itemInHand.getType() != blockMaterial) {
            return;
        }

        if (!canStack(blockMaterial)) {
            return;
        }

        Location location = block.getLocation();
        int amountInHand = itemInHand.getAmount();

        StackedBlockImpl stackedBlock = getStackedBlock(location);
        if (stackedBlock == null) {
            // Create new stack (including the block that was already there)
            if (createStack(location, blockMaterial, BigInteger.valueOf(amountInHand + 1)) == null) {
                return;
            }
            itemInHand.setAmount(0);
            Lang.send(player, "Blocks.Stack Created", new MiniMessagePlaceholder("amount", String.valueOf(amountInHand + 1)));
        } else {
            // Merge into existing stack
            mergeStack(location, blockMaterial, BigInteger.valueOf(amountInHand));
            itemInHand.setAmount(0);
        }
    }

    public void handleSneakBreak(Player player, Block block) {
        if (!player.isSneaking()) {
            return;
        }

        Location location = block.getLocation();
        StackedBlockImpl stackedBlock = getStackedBlock(location);
        if (stackedBlock == null) {
            return;
        }

        BigInteger amount = stackedBlock.getAmount();
        Material material = Material.getMaterial(stackedBlock.getMaterial());

        // Remove stack
        removeStack(location);
        
        // Remove the block from the world
        block.setType(Material.AIR);

        // Handle drops based on config
        StackedBlockBreakMode behavior = blockConfig.getSneakBreakBehavior();
        
        if (behavior == StackedBlockBreakMode.DROP_ALL) {
            // Drop all blocks
            int remaining = amount.intValue();
            
            while (remaining > 0) {
                int stackSize = Math.min(remaining, material.getMaxStackSize());
                ItemStack drop = new ItemStack(material, stackSize);
                
                if (blockConfig.isDropDirectlyToPlayer()) {
                    Map<Integer, ItemStack> overflow = player.getInventory().addItem(drop);
                    for (ItemStack overflowItem : overflow.values()) {
                        block.getWorld().dropItemNaturally(block.getLocation(), overflowItem);
                    }
                } else {
                    block.getWorld().dropItemNaturally(block.getLocation(), drop);
                }
                
                remaining -= stackSize;
            }
        } else if (behavior == StackedBlockBreakMode.FILL_INVENTORY) {
            // Fill inventory
            int remaining = amount.intValue();
            
            while (remaining > 0) {
                int stackSize = Math.min(remaining, material.getMaxStackSize());
                ItemStack drop = new ItemStack(material, stackSize);
                
                Map<Integer, ItemStack> overflow = player.getInventory().addItem(drop);
                if (!overflow.isEmpty()) {
                    // Inventory full, drop current overflow and stop
                    for (ItemStack overflowItem : overflow.values()) {
                        block.getWorld().dropItemNaturally(block.getLocation(), overflowItem);
                    }
                    break;
                }
                
                remaining -= stackSize;
            }
        } else if (behavior == StackedBlockBreakMode.DIRECT_GIVE) {
            // Direct give (fill inventory, drop overflow)
            int remaining = amount.intValue();
            
            while (remaining > 0) {
                int stackSize = Math.min(remaining, material.getMaxStackSize());
                ItemStack drop = new ItemStack(material, stackSize);
                
                Map<Integer, ItemStack> overflow = player.getInventory().addItem(drop);
                for (ItemStack overflowItem : overflow.values()) {
                    block.getWorld().dropItemNaturally(block.getLocation(), overflowItem);
                }
                
                remaining -= stackSize;
            }
        }

        Lang.send(player, "Blocks.Stack Broken", new MiniMessagePlaceholder("amount", amount.toString()));
    }

    @Override
    public boolean isEnabled() {
        return blockConfig.isEnabled();
    }

    public void updateHologram(StackedBlock stackedBlock) {
        Hologram hologram = stackedBlock.getHologram();
        if (hologram == null) {
            // Hologram doesn't exist, create it
            createHologram((StackedBlockImpl) stackedBlock);
        } else {
            // Update existing hologram
            hologram.updatePlaceholders(true);
        }
    }

    public Hologram createHologram(StackedBlockImpl stackedBlock) {
        // Remove existing hologram if it exists
        Hologram existingHologram = stackedBlock.getHologram();
        if (existingHologram != null) {
            HologramManager.removeHologram(existingHologram);
        }

        Hologram hologram = new Hologram(stackedBlock.getId().toString(), stackedBlock.getLocation().add(0.5 , 1.0, 0.5), blockConfig.getHologramFormat());
        hologram.registerPlaceholder(() -> {
            return new MiniMessagePlaceholder("amount", stackedBlock.getAmount().toString());
        }, 0);
        hologram.registerPlaceholder(() -> {
            return new MiniMessagePlaceholder("block-name", stackedBlock.getDisplayName());
        }, 0);

        HologramManager.createHologram(hologram);
        
        // Set the hologram on the stacked block
        stackedBlock.setHologram(hologram);

        return hologram;
    }
}

