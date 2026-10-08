package net.vortexdevelopment.ultimatestacker.stack.entity;

import net.kyori.adventure.text.Component;
import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.core.compatibility.entity.CompatibleEntity;
import com.songoda.core.compatibility.entity.impl.CompatibleFrog;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.entity.StackedEntity;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.entity.StackedEntityManager;
import net.vortexdevelopment.ultimatestacker.config.MobConfig;
import net.vortexdevelopment.ultimatestacker.config.MobsConfig;
import net.vortexdevelopment.ultimatestacker.config.item.MobSetting;
import net.vortexdevelopment.ultimatestacker.api.common.Keys;
import net.vortexdevelopment.ultimatestacker.stack.PdcKey;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.*;
import org.bukkit.material.Colorable;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.entity.Axolotl;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Wolf;
import org.bukkit.inventory.EntityEquipment;
import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;
import java.util.*;

@net.vortexdevelopment.vinject.annotation.component.Component
public class StackedEntityManagerImpl implements StackedEntityManager {

    /**
     * When true, {@link #handleEntitySpawn(LivingEntity)} skips stacking (breed-split spawns must not merge before love mode is applied).
     */
    public static final ThreadLocal<Boolean> SKIP_STACKING_ON_SPAWN = ThreadLocal.withInitial(() -> false);

    @Inject
    private MobConfig mobConfig;

    @Inject
    private MobsConfig mobsConfig;

    @Inject
    private StackBreedCooldownRegistry stackBreedCooldownRegistry;

    @Override
    public boolean isEnabled() {
        return mobConfig.isEnabled();
    }

    @Override
    public boolean canStack(EntityType entityType) {
        if (!mobConfig.isEnabled()) {
            return false;
        }
        
        MobSetting setting = mobsConfig.getSettings(entityType);
        if (setting != null && !setting.isEnabled()) {
            return false;
        }

        // Add any custom logic for entities that shouldn't be stackable
        return entityType.isAlive() && entityType.isSpawnable();
    }

    @Override
    public boolean canStack(LivingEntity entity) {
        if (!canStack(entity.getType())) {
            return false;
        }

        if (mobConfig.isStackOnlyFromSpawners()) {
            if (!entity.getPersistentDataContainer().has(Keys.SPAWNER_MOB, PersistentDataType.BYTE) &&
                !entity.getPersistentDataContainer().has(Keys.INITIAL_STACK, PersistentDataType.STRING)) {
                return false;
            }
        }

        // Check for ignored PDC keys
        List<String> ignoredKeys = mobConfig.getIgnoredPdcKeys();
        if (ignoredKeys != null && !ignoredKeys.isEmpty()) {
            for (String keyStr : ignoredKeys) {
                String[] parts = keyStr.split(":");
                NamespacedKey key;
                if (parts.length == 2) {
                    key = new NamespacedKey(parts[0], parts[1]);
                } else {
                    key = NamespacedKey.minecraft(keyStr);
                }

                if (PdcKey.isPresentOn(entity.getPersistentDataContainer(), key)) {
                    return false;
                }
            }
        }

        Long breedNoMergeUntil = entity.getPersistentDataContainer().get(Keys.BREED_NO_MERGE_UNTIL, PersistentDataType.LONG);
        if (breedNoMergeUntil != null && breedNoMergeUntil > 0) {
            long now = entity.getWorld().getFullTime();
            if (now < breedNoMergeUntil) {
                return false;
            }
        }

        return true;
    }

    @Override
    public StackedEntity getStackedEntity(LivingEntity entity) {
        // Get it from PDC
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        if (pdc.has(Keys.STACK_AMOUNT, PersistentDataType.STRING)) {
            return new StackedEntityImpl((LivingEntity) entity);
        }
        return null;
    }

    @Override
    public @NotNull StackedEntity createStack(@NotNull LivingEntity entity, @NotNull BigInteger amount) {
        StackedEntityImpl stackedEntity = new StackedEntityImpl(entity, amount);

        // Apply custom name if enabled
        if (mobConfig.isDisplayStackInName()) {
            updateName(stackedEntity);
        }

        return stackedEntity;
    }

    @Override
    public boolean mergeStack(@NotNull LivingEntity targetEntity, @NotNull LivingEntity sourceEntity) {
        if (!canStack(targetEntity) || !canStack(sourceEntity) || !targetEntity.getType().equals(sourceEntity.getType())) {
            return false;
        }

        StackedEntityImpl targetStack = (StackedEntityImpl) getStackedEntity(targetEntity);
        StackedEntityImpl sourceStack = (StackedEntityImpl) getStackedEntity(sourceEntity);

        if (targetStack == null) {
            targetStack = (StackedEntityImpl) createStack(targetEntity, BigInteger.ONE);
        }

        if (sourceStack == null) {
            sourceStack = new StackedEntityImpl(sourceEntity);
        }

        BigInteger sourceAmount = sourceStack.getAmount();
        
        // Check for max stack size
        MobSetting setting = mobsConfig.getSettings(targetEntity.getType());
        BigInteger max = BigInteger.valueOf(mobConfig.getMaxStackSize());
        
        if (setting != null && setting.getMaxStackSize() > 0) {
            max = BigInteger.valueOf(setting.getMaxStackSize());
        }

        if (targetStack.getAmount().add(sourceAmount).compareTo(max) > 0) {
            // Calculate how much we can actually add
            BigInteger canAdd = max.subtract(targetStack.getAmount());
            
            if (canAdd.compareTo(BigInteger.ZERO) <= 0) {
                // Already at max
                return false; 
            }

            boolean sourceWasBreedProduct = sourceEntity.getPersistentDataContainer().has(Keys.BREED_SPLIT_PRODUCT, PersistentDataType.BYTE);
            UUID sourceId = sourceEntity.getUniqueId();
            
            // Partial merge
            targetStack.addAmount(canAdd);
            
            // Subtract from source
            sourceStack.removeAmount(canAdd);
            
            // Clear session ID on survivor to ensure it can be re-processed if its state changed
            targetEntity.getPersistentDataContainer().remove(Keys.STACK_SESSION);

            boolean sourceRemoved = sourceStack.getAmount().compareTo(BigInteger.ZERO) <= 0;
            if (sourceRemoved) {
                sourceEntity.remove();
            } else if (mobConfig.isDisplayStackInName() && sourceEntity instanceof LivingEntity) {
                // Update source name
                updateName(sourceStack);
            }

            // Update target name
            if (mobConfig.isDisplayStackInName() && targetEntity instanceof LivingEntity) {
                updateName(targetStack);
            }

            if (mobConfig.isBreedSplitTrackStackCooldowns()) {
                long now = targetEntity.getWorld().getFullTime();
                if (sourceRemoved) {
                    stackBreedCooldownRegistry.onFullMerge(targetEntity.getUniqueId(), sourceId, targetStack.getAmount(), now);
                } else {
                    stackBreedCooldownRegistry.onPartialMerge(
                            targetEntity.getUniqueId(),
                            sourceId,
                            targetStack.getAmount(),
                            sourceStack.getAmount(),
                            now);
                }
                if (sourceRemoved && sourceWasBreedProduct) {
                    applyBreedSplitProductMerged(targetEntity, now);
                }
            }
            
            return true;
        }

        boolean sourceWasBreedProduct = sourceEntity.getPersistentDataContainer().has(Keys.BREED_SPLIT_PRODUCT, PersistentDataType.BYTE);
        UUID sourceId = sourceEntity.getUniqueId();

        targetStack.addAmount(sourceAmount);

        // Clear session ID on survivor to ensure it can be re-processed if its state changed
        targetEntity.getPersistentDataContainer().remove(Keys.STACK_SESSION);

        // Update name
        if (mobConfig.isDisplayStackInName() && targetEntity instanceof LivingEntity) {
            updateName(targetStack);
        }

        // Remove source entity
        sourceEntity.remove();

        if (mobConfig.isBreedSplitTrackStackCooldowns()) {
            long now = targetEntity.getWorld().getFullTime();
            stackBreedCooldownRegistry.onFullMerge(targetEntity.getUniqueId(), sourceId, targetStack.getAmount(), now);
            if (sourceWasBreedProduct) {
                applyBreedSplitProductMerged(targetEntity, now);
            }
        }

        return true;
    }

    private void applyBreedSplitProductMerged(LivingEntity survivor, long worldFullTime) {
        long cd = mobConfig.getBreedSplitStackBreedCooldownTicks();
        if (cd > 0) {
            stackBreedCooldownRegistry.addCooldownEnd(survivor.getUniqueId(), worldFullTime + cd);
        }
        if (mobConfig.isBreedSplitTrackMergedBackCount()) {
            stackBreedCooldownRegistry.incrementMergedBackCount(survivor.getUniqueId());
        }
    }

    @Override
    public void removeStack(@NotNull LivingEntity entity) {
        StackedEntity stackedEntity = getStackedEntity(entity);
        if (stackedEntity != null) {
            // Clear PDC
            entity.getPersistentDataContainer().remove(Keys.STACK_AMOUNT);

            // Clear custom name
            entity.setCustomName(null);
            entity.setCustomNameVisible(false);
        }
        stackBreedCooldownRegistry.clear(entity.getUniqueId());
    }

    @Override
    public void handleEntitySpawn(@NotNull LivingEntity entity) {
        if (Boolean.TRUE.equals(SKIP_STACKING_ON_SPAWN.get())) {
            return;
        }

        if (!canStack(entity)) {
            return;
        }

        BigInteger initialAmount = BigInteger.ONE;
        if (entity.getPersistentDataContainer().has(Keys.INITIAL_STACK, PersistentDataType.STRING)) {
            try {
                initialAmount = new BigInteger(entity.getPersistentDataContainer().get(Keys.INITIAL_STACK, PersistentDataType.STRING));
                entity.getPersistentDataContainer().remove(Keys.INITIAL_STACK);
                
                // Cap to max
                net.vortexdevelopment.ultimatestacker.config.item.MobSetting setting = mobsConfig.getSettings(entity.getType());
                BigInteger max = BigInteger.valueOf(mobConfig.getMaxStackSize());
                if (setting != null && setting.getMaxStackSize() > 0) {
                    max = BigInteger.valueOf(setting.getMaxStackSize());
                }
                
                if (initialAmount.compareTo(max) > 0) {
                    initialAmount = max;
                }
            } catch (Exception ignored) {}
        }

        // Create initial stack immediately to handle amounts > 1
        createStack(entity, initialAmount);

        if (!mobConfig.isInstantStacking()) {
            return;
        }

        // Check for nearby entities of the same type
        Collection<Entity> nearbyEntities = entity.getNearbyEntities(
                mobConfig.getMergeRadius(),
                mobConfig.getMergeRadius(),
                mobConfig.getMergeRadius()
        );

        for (Entity nearby : nearbyEntities) {
            if (nearby instanceof LivingEntity livingNear && (livingNear.isDead() || !livingNear.isValid() || livingNear.getHealth() <= 0)) {
                continue;
            }

            if (nearby.getType().equals(entity.getType()) && !nearby.getUniqueId().equals(entity.getUniqueId())) {
                if (!areSimilar(entity, (LivingEntity) nearby)) {
                    continue;
                }

                LivingEntity survivor = (LivingEntity) nearby;
                LivingEntity consumed = entity;

                MobConfig.MergeMethod method = mobConfig.getMergeMethod();
                if (method == MobConfig.MergeMethod.YOUNGEST) {
                    if (entity.getTicksLived() < nearby.getTicksLived()) {
                        survivor = entity;
                        consumed = (LivingEntity) nearby;
                    }
                } else if (method == MobConfig.MergeMethod.OLDEST) {
                    if (nearby.getTicksLived() > entity.getTicksLived()) {
                        survivor = (LivingEntity) nearby;
                        consumed = entity;
                    }
                }

                if (mergeStack(survivor, consumed)) {
                    if (survivor != entity) {
                        return; // Successfully merged, and entity was removed
                    }
                }
            }
        }
    }

    @Override
    public void updateName(StackedEntity stackedEntity) {
        LivingEntity entity = stackedEntity.getEntity();

        // If entity is player-named, do not overwrite the name
        if (entity.getPersistentDataContainer().has(Keys.CUSTOM_NAMED, PersistentDataType.BYTE)) {
            return;
        }
        
        boolean isSpawnerMob = entity.getPersistentDataContainer().has(Keys.SPAWNER_MOB, PersistentDataType.BYTE);
        
        if (stackedEntity.getAmount().compareTo(BigInteger.ONE) <= 0 && !isSpawnerMob) {
            entity.setCustomName(null);
            entity.setCustomNameVisible(false);
            return;
        }

        String format = mobConfig.getStackNameFormat();
        Object typeValue = mobsConfig.getDisplayNameComponent(entity.getType());

        MobSetting setting = mobsConfig.getSettings(entity.getType());
        if (setting != null && setting.getFormat() != null && !setting.getFormat().isEmpty()) {
            format = setting.getFormat();
        }

        List<MiniMessagePlaceholder> placeholders = new ArrayList<>(Lang.staticPlaceholders);
        placeholders.add(new MiniMessagePlaceholder("amount", stackedEntity.getAmount().toString()));

        if (typeValue instanceof Component comp) {
            placeholders.add(new MiniMessagePlaceholder("type", comp));
        } else {
            placeholders.add(new MiniMessagePlaceholder("type", (String) typeValue));
        }

        Component name = AdventureUtils.formatComponent(
                format,
                placeholders.toArray(new MiniMessagePlaceholder[0])
        );

        entity.setCustomName(AdventureUtils.toLegacy(name));
        entity.setCustomNameVisible(!mobConfig.isDisplayStackNameOnLookOnly());
    }

    @Override
    public boolean areSimilar(@NotNull LivingEntity le1, @NotNull LivingEntity le2) {
        if (le1.getType() != le2.getType()) return false;

        if (le1 instanceof Animals a1 && le2 instanceof Animals a2) {
            long now = le1.getWorld().getFullTime();
            boolean block1 = a1.getLoveModeTicks() > 0 && !loveExpiredForStackMerge(a1, now);
            boolean block2 = a2.getLoveModeTicks() > 0 && !loveExpiredForStackMerge(a2, now);
            if (block1 || block2) {
                return false;
            }
        }

        List<String> checks = mobConfig.getActiveChecks();

        if (checks.contains("AGE") && le1 instanceof Ageable a1 && le2 instanceof Ageable a2) {
            if (a1.isAdult() != a2.isAdult()) return false;
        }

        if (checks.contains("TAMED") && le1 instanceof Tameable t1 && le2 instanceof Tameable t2) {
            if (t1.isTamed() != t2.isTamed()) return false;
            if (t1.isTamed() && !Objects.equals(t1.getOwner(), t2.getOwner())) return false;
        }

        if (checks.contains("COLOR")) {
            if (le1 instanceof Colorable c1 && le2 instanceof Colorable c2) {
                if (c1.getColor() != c2.getColor()) return false;
            }
            if (le1 instanceof Wolf w1 && le2 instanceof Wolf w2) {
                if (w1.getCollarColor() != w2.getCollarColor()) return false;
            }
        }

        if (checks.contains("VARIANT")) {
            if (le1 instanceof Parrot p1 && le2 instanceof Parrot p2) {
                if (p1.getVariant() != p2.getVariant()) return false;
            }
            if (le1 instanceof Axolotl a1 && le2 instanceof Axolotl a2) {
                if (a1.getVariant() != a2.getVariant()) return false;
            }
            if (CompatibleEntity.FROG.isEntity(le1) && CompatibleEntity.FROG.isEntity(le2)) {
                CompatibleFrog cf1 = new CompatibleFrog(le1);
                CompatibleFrog cf2 = new CompatibleFrog(le2);
                if (cf1.getVariant() != cf2.getVariant()) return false;
            }
            if (le1 instanceof MushroomCow m1 && le2 instanceof MushroomCow m2) {
                if (m1.getVariant() != m2.getVariant()) return false;
            }
        }

        if (checks.contains("HAS_EQUIPMENT")) {
            if (!hasSameEquipment(le1, le2)) return false;
        }

        return true;
    }

    private boolean hasSameEquipment(LivingEntity e1, LivingEntity e2) {
        EntityEquipment eq1 = e1.getEquipment();
        EntityEquipment eq2 = e2.getEquipment();
        if (eq1 == null && eq2 == null) return true;
        if (eq1 == null || eq2 == null) return false;

        // Simplistic check: if one has items and other doesn't
        boolean e1Has = !isAir(eq1.getItemInMainHand()) || !isAir(eq1.getHelmet()) || !isAir(eq1.getChestplate()) || !isAir(eq1.getLeggings()) || !isAir(eq1.getBoots());
        boolean e2Has = !isAir(eq2.getItemInMainHand()) || !isAir(eq2.getHelmet()) || !isAir(eq2.getChestplate()) || !isAir(eq2.getLeggings()) || !isAir(eq2.getBoots());

        return e1Has == e2Has;
    }

    private boolean isAir(org.bukkit.inventory.ItemStack stack) {
        return stack == null || stack.getType() == Material.AIR;
    }

    /**
     * After the short no-merge window ({@link Keys#BREED_NO_MERGE_UNTIL}) ends, allow stacking again even if vanilla love mode is still active.
     */
    private static boolean loveExpiredForStackMerge(Animals animal, long worldFullTime) {
        Long until = animal.getPersistentDataContainer().get(Keys.BREED_NO_MERGE_UNTIL, PersistentDataType.LONG);
        return until != null && until > 0 && worldFullTime >= until;
    }
}
