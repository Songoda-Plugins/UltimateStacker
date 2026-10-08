package net.vortexdevelopment.ultimatestacker.stack.spawner.listener;
 
import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.core.vinject.annotation.RegisterListener;
import net.vortexdevelopment.ultimatestacker.api.common.Keys;
import net.vortexdevelopment.ultimatestacker.api.common.NaturalSpawnerNoPermissionBehavior;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.entity.StackedEntityManager;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.spawner.StackedSpawnerManager;
import net.vortexdevelopment.ultimatestacker.config.SpawnerConfig;
import net.vortexdevelopment.ultimatestacker.repository.SpawnerRepository;
import net.vortexdevelopment.ultimatestacker.stack.spawner.SpawnerItemHandler;
import net.vortexdevelopment.ultimatestacker.stack.spawner.SpawnerMobEffects;
import net.vortexdevelopment.ultimatestacker.stack.spawner.StackedSpawnerImpl;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.Map;

import java.math.BigInteger;
import java.util.concurrent.ThreadLocalRandom;

@RegisterListener
public class SpawnerListener implements Listener {

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private StackedSpawnerManager spawnerService;

    @Inject
    private SpawnerRepository spawnerRepository;

    @Inject
    private SpawnerItemHandler spawnerItemHandler;

    @Inject
    private StackedEntityManager stackedEntityManager;


    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!spawnerConfig.isEnabled()) {
            return;
        }

        Block block = event.getBlock();
        if (block.getType() != Material.SPAWNER) {
            return;
        }

        // Apply Spawner Type from PDC
        org.bukkit.inventory.ItemStack item = event.getItemInHand();
        if (item.hasItemMeta()) {
             PersistentDataContainer container = item.getItemMeta().getPersistentDataContainer();
             if (container.has(Keys.SPAWNER_TYPE, PersistentDataType.STRING)) {
                 try {
                     String typeName = container.get(Keys.SPAWNER_TYPE, PersistentDataType.STRING);
                     org.bukkit.entity.EntityType type = org.bukkit.entity.EntityType.valueOf(typeName);
                     if (block.getState() instanceof CreatureSpawner spawner) {
                         spawner.setSpawnedType(type);
                         spawner.update();
                     }
                 } catch (Exception ignored) {}
             }
        }

        StackedSpawner stackedSpawner = spawnerService.createStackedSpawner(event);
        if (stackedSpawner == null) {
            return;
        }


        if (item.hasItemMeta()) {
             PersistentDataContainer container = item.getItemMeta().getPersistentDataContainer();
             if (container.has(Keys.SPAWNER_AMOUNT, PersistentDataType.INTEGER)) {
                 int amountInt = container.get(Keys.SPAWNER_AMOUNT, PersistentDataType.INTEGER);
                 if (amountInt > 1) {
                     if (stackedSpawner instanceof StackedSpawnerImpl impl) {
                         impl.setAmount(BigInteger.valueOf(amountInt));
                         spawnerRepository.save(impl);
                         spawnerService.updateHologram(impl);
                     }
                 }
             } else if (container.has(Keys.SPAWNER_AMOUNT, PersistentDataType.STRING)) {
                 try {
                     BigInteger amount = new BigInteger(container.get(Keys.SPAWNER_AMOUNT, PersistentDataType.STRING));
                     if (amount.compareTo(BigInteger.ONE) > 0) {
                         if (stackedSpawner instanceof StackedSpawnerImpl impl) {
                             impl.setAmount(amount);
                             spawnerRepository.save(impl);
                             spawnerService.updateHologram(impl);
                         }
                     }
                 } catch (NumberFormatException ignored) {}
             }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!spawnerConfig.isEnabled()) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        
        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.SPAWNER) return;
        
        org.bukkit.inventory.ItemStack item = event.getItem();
        boolean isSpawnerItem = (item != null && item.getType() == Material.SPAWNER);
        
        // Stacking Logic
        if (isSpawnerItem && item != null) {
            StackedSpawner stackedSpawner = spawnerService.getStackedSpawner(block.getLocation());
            if (stackedSpawner instanceof StackedSpawnerImpl impl) {
                org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    CreatureSpawner blockState = (CreatureSpawner) block.getState();
                    String blockTypeName = blockState.getSpawnedType().name();
                    String itemTypeName = null;

                    PersistentDataContainer container = meta.getPersistentDataContainer();
                    if (container.has(Keys.SPAWNER_TYPE, PersistentDataType.STRING)) {
                        itemTypeName = container.get(Keys.SPAWNER_TYPE, PersistentDataType.STRING);
                    } else if (meta instanceof org.bukkit.inventory.meta.BlockStateMeta bsm && bsm.getBlockState() instanceof CreatureSpawner cs) {
                        itemTypeName = cs.getSpawnedType().name();
                    }
                    
                    if (itemTypeName != null && itemTypeName.equals(blockTypeName)) {
                          BigInteger amountPerItem = BigInteger.ONE;
                          if (container.has(Keys.SPAWNER_AMOUNT, PersistentDataType.INTEGER)) {
                              amountPerItem = BigInteger.valueOf(container.get(Keys.SPAWNER_AMOUNT, PersistentDataType.INTEGER));
                          } else if (container.has(Keys.SPAWNER_AMOUNT, PersistentDataType.STRING)) {
                              try {
                                  amountPerItem = new BigInteger(container.get(Keys.SPAWNER_AMOUNT, PersistentDataType.STRING));
                              } catch (Exception ignored) {}
                          }
                          
                          BigInteger totalInHand = amountPerItem.multiply(BigInteger.valueOf(item.getAmount()));
                          BigInteger currentAmount = impl.getAmount();
                          BigInteger maxAmount = BigInteger.valueOf(spawnerConfig.getMaxStackSize());
                          
                          if (currentAmount.compareTo(maxAmount) >= 0) {
                              com.songoda.core.text.lang.Lang.send(event.getPlayer(), "Spawners.Max Reached", new com.songoda.core.text.MiniMessagePlaceholder("max", maxAmount.toString()));
                              event.setCancelled(true);
                              return;
                          }

                          BigInteger canAdd = maxAmount.subtract(currentAmount);
                          BigInteger toAdd = totalInHand.min(canAdd);

                          impl.addAmount(toAdd);
                          spawnerRepository.save(impl);
                          
                          event.setCancelled(true);
                          
                          // Update item in hand
                          BigInteger remaining = totalInHand.subtract(toAdd);
                          if (remaining.compareTo(BigInteger.ZERO) <= 0) {
                              item.setAmount(0);
                          } else {
                              // If remaining is less than the original per-item amount, update PDC
                              if (remaining.compareTo(amountPerItem) < 0) {
                                  // Update the single item
                                  item.setAmount(1);
                                  ItemMeta updatedMeta = item.getItemMeta();
                                  if (updatedMeta != null) {
                                      updatedMeta.getPersistentDataContainer().set(Keys.SPAWNER_AMOUNT, PersistentDataType.STRING, remaining.toString());
                                      updateSpawnerItemName(updatedMeta, blockState.getSpawnedType(), remaining);
                                      item.setItemMeta(updatedMeta);
                                  }
                              } else {
                                  // We have at least one full item's worth remaining
                                  BigInteger fullItemsLeft = remaining.divide(amountPerItem);
                                  BigInteger partialLeft = remaining.remainder(amountPerItem);
                                  
                                  item.setAmount(fullItemsLeft.intValue());
                                  if (partialLeft.compareTo(BigInteger.ZERO) > 0) {
                                      // Give partial item separately
                                      ItemStack partialItem = item.clone();
                                      partialItem.setAmount(1);
                                      ItemMeta pMeta = partialItem.getItemMeta();
                                      if (pMeta != null) {
                                          pMeta.getPersistentDataContainer().set(Keys.SPAWNER_AMOUNT, PersistentDataType.STRING, partialLeft.toString());
                                          updateSpawnerItemName(pMeta, blockState.getSpawnedType(), partialLeft);
                                          partialItem.setItemMeta(pMeta);
                                      }
                                      Map<Integer, ItemStack> left = event.getPlayer().getInventory().addItem(partialItem);
                                      for (ItemStack leftItem : left.values()) {
                                          event.getPlayer().getWorld().dropItemNaturally(event.getPlayer().getLocation(), leftItem);
                                      }
                                  }
                              }
                          }
                          
                          spawnerService.updateHologram(impl);
                          com.songoda.core.text.lang.Lang.send(event.getPlayer(), "Spawners.Spawners Merged", new com.songoda.core.text.MiniMessagePlaceholder("amount", toAdd.toString()));
                          return;
                    }
                }
            }
        }
        
        // GUI Opening Logic
        /* Currently Unsupported
        if (spawnerConfig.isGuiEnabled()) {
             if (event.getPlayer().isSneaking()) return;
             event.setCancelled(true);
             spawnerUpgradeGui.openGui(event.getPlayer(), block.getLocation());
        }
        */
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!spawnerConfig.isEnabled()) return;

        Block block = event.getBlock();
        if (block.getType() != Material.SPAWNER) return;

        StackedSpawner stackedSpawner = spawnerService.getStackedSpawner(block.getLocation());
        if (stackedSpawner instanceof StackedSpawnerImpl impl) {
            handleStackedSpawnerBreak(event, block, impl);
            return;
        }

        handleNaturalSpawnerBreak(event, block);
    }

    private void handleStackedSpawnerBreak(BlockBreakEvent event, Block block, StackedSpawnerImpl impl) {
        org.bukkit.block.BlockState state = block.getState();
        event.setCancelled(true);

        boolean canDrop = computeCanDropSpawnerItem(event.getPlayer());

        BigInteger removeAmount = BigInteger.ONE;
        if (event.getPlayer().isSneaking()) {
            removeAmount = impl.getAmount();
        }

        impl.removeAmount(removeAmount);

        if (impl.getAmount().compareTo(BigInteger.ZERO) <= 0) {
            spawnerService.deleteStackedSpawner(impl);
            block.setType(Material.AIR);
        } else {
            spawnerRepository.save(impl);
            spawnerService.updateHologram(impl);
        }

        if (canDrop && state instanceof CreatureSpawner spawner) {
            ItemStack drop = spawnerItemHandler.createSpawnerItem(spawner.getSpawnedType(), removeAmount);
            deliverSpawnerDrop(event.getPlayer(), block, drop);
        }
    }

    private void handleNaturalSpawnerBreak(BlockBreakEvent event, Block block) {
        if (!spawnerConfig.isNaturalSpawnersEnabled()) {
            return;
        }
        if (!(block.getState() instanceof CreatureSpawner spawner)) {
            return;
        }
        EntityType spawnedType = spawner.getSpawnedType();
        if (spawnedType == null || spawnedType == EntityType.UNKNOWN) {
            return;
        }

        Player player = event.getPlayer();

        if (spawnerConfig.isNaturalSpawnersRequirePermission() && !player.hasPermission("ultimatestacker.break.natural")) {
            if (spawnerConfig.getNaturalSpawnersWithoutPermission() == NaturalSpawnerNoPermissionBehavior.CANCEL_AND_MESSAGE) {
                event.setCancelled(true);
                com.songoda.core.text.lang.Lang.send(player, "Spawners.Natural No Permission");
            }
            return;
        }

        event.setCancelled(true);
        boolean canDrop = computeCanDropSpawnerItem(player);
        block.setType(Material.AIR);

        if (canDrop) {
            ItemStack drop = spawnerItemHandler.createSpawnerItem(spawnedType, BigInteger.ONE);
            deliverSpawnerDrop(player, block, drop);
        }
    }

    private boolean computeCanDropSpawnerItem(Player player) {
        org.bukkit.inventory.ItemStack handItem = player.getInventory().getItemInMainHand();
        boolean hasSilkTouch = handItem != null && handItem.getEnchantments().containsKey(org.bukkit.enchantments.Enchantment.SILK_TOUCH);
        if (spawnerConfig.isSilkTouchRequired() && !hasSilkTouch) {
            return player.hasPermission("ultimatestacker.bypass.silktouch");
        }
        return true;
    }

    private void deliverSpawnerDrop(Player player, Block block, ItemStack drop) {
        if (spawnerConfig.isDropToInventory()) {
            player.getInventory().addItem(drop).forEach((idx, rem) ->
                    block.getWorld().dropItemNaturally(block.getLocation(), rem));
        } else {
            block.getWorld().dropItemNaturally(block.getLocation(), drop);
        }
    }
    


    @EventHandler(priority = EventPriority.HIGH)
    public void onSpawnerSpawn(SpawnerSpawnEvent event) {
        if (!spawnerConfig.isEnabled()) {
            return;
        }

        CreatureSpawner spawner = event.getSpawner();
        if (spawner == null) return;

        StackedSpawner stackedSpawner = spawnerService.getStackedSpawner(spawner.getBlock().getLocation());
        if (stackedSpawner == null) {
            return;
        }

        spawnerService.applyUpgrades(stackedSpawner, spawner);

        event.setCancelled(true);

        BigInteger minSpawn = stackedSpawner.getAmount();
        int spawnCount = spawner.getSpawnCount();
        BigInteger max = minSpawn.multiply(BigInteger.valueOf(Math.max(1, spawnCount)));
        
        BigInteger spawnedAmount = minSpawn;
        if (max.compareTo(minSpawn) > 0) {
            if (max.compareTo(BigInteger.valueOf(Long.MAX_VALUE)) < 0) {
                spawnedAmount = BigInteger.valueOf(ThreadLocalRandom.current().nextLong(minSpawn.longValue(), max.longValue() + 1));
            } else {
                // Fallback for massive BigIntegers
                BigInteger range = max.subtract(minSpawn).add(BigInteger.ONE);
                BigInteger offset = new BigInteger(range.bitLength(), ThreadLocalRandom.current());
                while (offset.compareTo(range) >= 0) {
                    offset = new BigInteger(range.bitLength(), ThreadLocalRandom.current());
                }
                spawnedAmount = minSpawn.add(offset);
            }
        }

        BigInteger finalAmount = spawnedAmount;
        Entity spawned = event.getLocation().getWorld().spawnEntity(event.getLocation(), event.getEntityType());
        if (!(spawned instanceof LivingEntity e)) {
            return;
        }
        e.getPersistentDataContainer().set(
                Keys.INITIAL_STACK,
                PersistentDataType.STRING,
                finalAmount.toString()
        );
        e.getPersistentDataContainer().set(Keys.SPAWNER_MOB, PersistentDataType.BYTE, (byte) 1);
        SpawnerMobEffects.applyIfSpawnerMob(e, spawnerConfig);
        // CreatureSpawnEvent (CUSTOM) runs before INITIAL_STACK exists, so MobStackListener skips
        // handleEntitySpawn - apply stack size and instant-merge here.
        stackedEntityManager.handleEntitySpawn(e);
    }

    public void updateSpawnerItemName(ItemMeta meta, org.bukkit.entity.EntityType type, BigInteger amount) {
        spawnerItemHandler.updateSpawnerItemName(meta, type, amount);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerUseEgg(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.SPAWNER) return;
        ItemStack item = event.getItem();
        if (item == null || !item.getType().name().endsWith("_SPAWN_EGG")) return;

        if (spawnerConfig.isDisableMobEggUsage()) {
            com.songoda.core.text.lang.Lang.send(event.getPlayer(), "Spawners.Egg Usage Disabled");
            event.setCancelled(true);
            return;
        }

        StackedSpawner stackedSpawner = spawnerService.getStackedSpawner(block.getLocation());
        if (stackedSpawner instanceof StackedSpawnerImpl impl) {
            if (spawnerConfig.isRequireEggPerSpawner() && event.getPlayer().getGameMode() != org.bukkit.GameMode.CREATIVE) {
                BigInteger spawnerAmount = impl.getAmount();

                if (BigInteger.valueOf(item.getAmount()).compareTo(spawnerAmount) < 0) {
                    com.songoda.core.text.lang.Lang.send(event.getPlayer(), "Spawners.Insufficient Eggs", new com.songoda.core.text.MiniMessagePlaceholder("amount", spawnerAmount.toString()));
                    event.setCancelled(true);
                    return;
                }

                // Consume extra eggs (Minecraft's internal logic will consume 1 if not cancelled)
                if (spawnerAmount.compareTo(BigInteger.ONE) > 0) {
                    item.setAmount(item.getAmount() - (spawnerAmount.intValue() - 1));
                }
            }

            // Update type in cache on next tick when the block state has updated
            org.bukkit.Bukkit.getScheduler().runTask(org.bukkit.plugin.java.JavaPlugin.getPlugin(net.vortexdevelopment.ultimatestacker.UltimateStacker.class), () -> {
                if (block.getState() instanceof CreatureSpawner cs) {
                    impl.setEntityType(cs.getSpawnedType());
                }
            });
        }
    }
}
