package com.songoda.ultimatestacker.stack.entity.breed;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntityManager;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.config.MobsConfig;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.stack.entity.StackedEntityImpl;
import com.songoda.ultimatestacker.stack.entity.StackedEntityManagerImpl;
import com.songoda.ultimatestacker.stack.entity.death.MobEntityStateCopy;
import com.songoda.ultimatestacker.stack.entity.merge.MobStackCandidates;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerMobEffects;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Breedable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigInteger;
import java.util.Collection;

public final class MobBreedSplitHandler {

    private MobBreedSplitHandler() {
    }

    public static int countSameTypeNearby(LivingEntity center, EntityType type, double radius) {
        if (!SchedulerUtils.isOwnedByCurrentRegion(center)) {
            return 0;
        }

        int n = center.getType() == type && center.isValid() && !center.isDead() ? 1 : 0;
        Collection<Entity> nearby = MobStackCandidates.around(center, radius);
        for (Entity e : nearby) {
            if (e.getType() != type || !(e instanceof LivingEntity living) || living.isDead()) {
                continue;
            }
            if (e.getUniqueId().equals(center.getUniqueId())) {
                continue;
            }
            n++;
        }
        return n;
    }

    public static void handleBreedSplit(PlayerInteractEntityEvent event, MobConfig mobConfig, MobsConfig mobsConfig,
                                        StackedEntityManager mobStackerService,
                                        StackBreedCooldownRegistry stackBreedCooldownRegistry,
                                        SpawnerConfig spawnerConfig) {
        if (!mobConfig.isEnabled() || !mobConfig.isBreedSplitEnabled()) {
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Entity target = event.getRightClicked();
        if (!(target instanceof LivingEntity livingTarget)) {
            return;
        }
        Player player = event.getPlayer();
        if (!SchedulerUtils.isOwnedByCurrentRegion(player)
                || !SchedulerUtils.isOwnedByCurrentRegion(livingTarget)) {
            return;
        }
        if (!(livingTarget instanceof Ageable ageable) || !ageable.isAdult()) {
            return;
        }
        if (livingTarget instanceof Breedable breedable && !breedable.canBreed()) {
            return;
        }

        StackedEntityImpl stack = (StackedEntityImpl) mobStackerService.getStackedEntity(livingTarget);
        if (stack == null || stack.getAmount().compareTo(BigInteger.ONE) <= 0) {
            return;
        }

        ItemStack item = player.getInventory().getItemInMainHand();
        if (!AnimalBreedItems.isBreedItem(livingTarget, item)) {
            return;
        }

        if (mobConfig.isBreedSplitTrackStackCooldowns()) {
            long now = livingTarget.getWorld().getFullTime();
            if (stackBreedCooldownRegistry.isFullStackOnBreedCooldown(stack.getAmount(), livingTarget.getUniqueId(), now)) {
                event.setCancelled(true);
                long waitTicks = stackBreedCooldownRegistry.shortestRemainingWaitTicks(livingTarget.getUniqueId(), now);
                double sec = waitTicks / 20.0;
                Lang.send(player, "Mobs.Breed Stack All Cooling",
                        new MiniMessagePlaceholder("seconds", String.format("%.1f", sec)));
                return;
            }
        }

        if (mobConfig.isBreedSplitNearbyLimitEnabled()) {
            int cap = mobConfig.getBreedSplitNearbyMaxEntities();
            double r = mobConfig.getBreedSplitNearbyLimitRadius();
            if (cap > 0 && r >= 0) {
                int nearbyCount = countSameTypeNearby(livingTarget, livingTarget.getType(), r);
                if (nearbyCount >= cap) {
                    event.setCancelled(true);
                    Lang.send(player, "Mobs.Breed Nearby Limit",
                            new MiniMessagePlaceholder("type", mobsConfig.getDisplayName(livingTarget.getType())),
                            new MiniMessagePlaceholder("count", String.valueOf(nearbyCount)),
                            new MiniMessagePlaceholder("max", String.valueOf(cap)),
                            new MiniMessagePlaceholder("radius", String.valueOf(r)));
                    return;
                }
            }
        }

        event.setCancelled(true);
        Location loc = MobStackCandidates.splitLocationWithinEntityChunk(livingTarget);
        BigInteger originalAmount = stack.getAmount();
        int originalLoveModeTicks = livingTarget instanceof Animals animals ? animals.getLoveModeTicks() : 0;
        String originalSession = livingTarget.getPersistentDataContainer().get(Keys.STACK_SESSION, PersistentDataType.STRING);
        ItemStack originalItem = item.clone();
        boolean creative = player.getGameMode() == GameMode.CREATIVE;
        LivingEntity split = null;
        boolean wasSkippingStacking = Boolean.TRUE.equals(StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.get());
        try {
            StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.set(true);
            split = (LivingEntity) livingTarget.getWorld().spawnEntity(loc, livingTarget.getType());
            if (split == null || !split.isValid()) {
                throw new IllegalStateException("Failed to spawn the breed-split entity");
            }

            MobEntityStateCopy.copyPersistentData(livingTarget, split);
            MobEntityStateCopy.copyEntityAttributes(livingTarget, split);
            SpawnerMobEffects.applyIfSpawnerMob(split, spawnerConfig);
            split.getPersistentDataContainer().remove(Keys.STACK_SESSION);
            mobStackerService.createStack(split, BigInteger.ONE);

            if (livingTarget instanceof Animals original) {
                original.setLoveModeTicks(0);
            }
            if (split instanceof Animals lover) {
                lover.setLoveModeTicks(600);
            }

            split.getPersistentDataContainer().set(Keys.BREED_SPLIT_PRODUCT, PersistentDataType.BYTE, (byte) 1);
            long now = livingTarget.getWorld().getFullTime();
            long until = now + Math.max(0L, mobConfig.getBreedSplitCooldownTicks());
            if (until > now) {
                split.getPersistentDataContainer().set(Keys.BREED_NO_MERGE_UNTIL, PersistentDataType.LONG, until);
            }

            stack.removeAmount(BigInteger.ONE);
            livingTarget.getPersistentDataContainer().remove(Keys.STACK_SESSION);
            mobStackerService.updateName(stack);

            if (!creative) {
                if (item.getType() == Material.TROPICAL_FISH_BUCKET) {
                    item.setType(Material.WATER_BUCKET);
                    item.setAmount(1);
                } else if (item.getAmount() > 0) {
                    item.setAmount(item.getAmount() - 1);
                }
            }
        } catch (RuntimeException | Error exception) {
            if (split != null) {
                try {
                    split.remove();
                } catch (RuntimeException cleanupException) {
                    exception.addSuppressed(cleanupException);
                }
            }
            try {
                stack.setAmount(originalAmount);
                if (livingTarget instanceof Animals animals) {
                    animals.setLoveModeTicks(originalLoveModeTicks);
                }
                if (originalSession == null) {
                    livingTarget.getPersistentDataContainer().remove(Keys.STACK_SESSION);
                } else {
                    livingTarget.getPersistentDataContainer().set(Keys.STACK_SESSION, PersistentDataType.STRING, originalSession);
                }
                mobStackerService.updateName(stack);
                if (!creative) {
                    player.getInventory().setItemInMainHand(originalItem);
                }
            } catch (RuntimeException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            throw exception;
        } finally {
            StackedEntityManagerImpl.SKIP_STACKING_ON_SPAWN.set(wasSkippingStacking);
        }
    }
}
