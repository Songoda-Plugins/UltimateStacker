package com.songoda.ultimatestacker.stack.entity.merge;

import com.songoda.core.compatibility.entity.CompatibleEntity;
import com.songoda.core.compatibility.entity.impl.CompatibleFrog;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.config.MobConfig;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Axolotl;
import org.bukkit.entity.Cat;
import org.bukkit.entity.ChestedHorse;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fox;
import org.bukkit.entity.Hoglin;
import org.bukkit.entity.Horse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Llama;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Pig;
import org.bukkit.entity.PufferFish;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Snowman;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.TropicalFish;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.material.Colorable;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Set;

public final class MobSimilarityEvaluator {

    private MobSimilarityEvaluator() {
    }

    public static boolean loveExpiredForStackMerge(Animals animal, long worldFullTime) {
        Long until = animal.getPersistentDataContainer().get(Keys.BREED_NO_MERGE_UNTIL, PersistentDataType.LONG);
        return until != null && until > 0 && worldFullTime >= until;
    }

    public static boolean canFly(LivingEntity entity) {
        return switch (entity.getType()) {
            case GHAST, BLAZE, PHANTOM, BAT, BEE, PARROT, VEX, WITHER -> true;
            default -> {
                if (entity.getType().name().equals("ALLAY")) {
                    yield true;
                }
                yield false;
            }
        };
    }

    public static boolean isOnGroundOrSurface(LivingEntity entity) {
        if (entity.isOnGround() || entity.isSwimming() || entity.isInWater() || entity.isInsideVehicle()) {
            return true;
        }
        Location loc = entity.getLocation();
        World world = loc.getWorld();
        if (world == null) {
            return false;
        }
        try {
            int blockX = loc.getBlockX();
            int blockY = loc.getBlockY();
            int blockZ = loc.getBlockZ();
            Block feet = world.getBlockAt(blockX, blockY, blockZ);
            if (feet != null && feet.getType().isSolid()) {
                return true;
            }
            Block below = world.getBlockAt(blockX, blockY - 1, blockZ);
            if (below != null && below.getType().isSolid()) {
                return true;
            }
            int subY = (int) Math.floor(loc.getY() - 0.2);
            if (subY != blockY - 1) {
                Block sub = world.getBlockAt(blockX, subY, blockZ);
                if (sub != null && sub.getType().isSolid()) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static boolean isSimilar(@NotNull LivingEntity le1, @NotNull LivingEntity le2, @NotNull MobConfig mobConfig) {
        EntityType type = le1.getType();
        if (type != le2.getType()) {
            return false;
        }

        if (le1 instanceof Animals a1 && le2 instanceof Animals a2) {
            long now = le1.getWorld().getFullTime();
            boolean block1 = a1.getLoveModeTicks() > 0 && !loveExpiredForStackMerge(a1, now);
            boolean block2 = a2.getLoveModeTicks() > 0 && !loveExpiredForStackMerge(a2, now);
            if (block1 || block2) {
                return false;
            }
        }

        Set<String> checks = mobConfig.getActiveChecksSet();
        if (checks.isEmpty()) {
            return true;
        }

        if (checks.contains("SPAWN_REASON")) {
            if (!Objects.equals(
                    le1.getPersistentDataContainer().get(Keys.SPAWN_REASON, PersistentDataType.STRING),
                    le2.getPersistentDataContainer().get(Keys.SPAWN_REASON, PersistentDataType.STRING))) {
                return false;
            }
        }

        if (checks.contains("NERFED") && le1.hasAI() != le2.hasAI()) {
            return false;
        }

        if (checks.contains("HAS_EQUIPMENT") && !hasSameEquipment(le1, le2, mobConfig)) {
            return false;
        }

        if (checks.contains("AGE") && le1 instanceof Ageable a1 && le2 instanceof Ageable a2) {
            if (a1.isAdult() != a2.isAdult()) {
                return false;
            }
        }

        if (checks.contains("TAMED") && le1 instanceof Tameable t1 && le2 instanceof Tameable t2) {
            if (t1.isTamed() != t2.isTamed()) {
                return false;
            }
            if (t1.isTamed() && !Objects.equals(t1.getOwner(), t2.getOwner())) {
                return false;
            }
        }

        switch (type) {
            case ZOMBIE, ZOMBIE_VILLAGER, DROWNED, HUSK, PIGLIN, ZOMBIFIED_PIGLIN -> {
                if (checks.contains("ZOMBIE_BABY") && le1 instanceof Zombie z1 && le2 instanceof Zombie z2) {
                    if (z1.isBaby() != z2.isBaby()) {
                        return false;
                    }
                }
            }
            case SHEEP -> {
                if (checks.contains("SHEEP_SHEARED") && le1 instanceof Sheep s1 && le2 instanceof Sheep s2) {
                    if (s1.isSheared() != s2.isSheared()) {
                        return false;
                    }
                }
                if (checks.contains("COLOR") && le1 instanceof Colorable c1 && le2 instanceof Colorable c2) {
                    if (c1.getColor() != c2.getColor()) {
                        return false;
                    }
                }
            }
            case WOLF -> {
                if (checks.contains("COLOR") && le1 instanceof Wolf w1 && le2 instanceof Wolf w2) {
                    if (w1.getCollarColor() != w2.getCollarColor()) {
                        return false;
                    }
                }
            }
            case LLAMA, TRADER_LLAMA -> {
                if (checks.contains("COLOR") && le1 instanceof Llama l1 && le2 instanceof Llama l2) {
                    if (l1.getColor() != l2.getColor()) {
                        return false;
                    }
                }
                if (checks.contains("LLAMA_STRENGTH") && le1 instanceof Llama l1 && le2 instanceof Llama l2) {
                    if (l1.getStrength() != l2.getStrength()) {
                        return false;
                    }
                }
            }
            case SHULKER -> {
                if (checks.contains("COLOR") && le1 instanceof Colorable c1 && le2 instanceof Colorable c2) {
                    if (c1.getColor() != c2.getColor()) {
                        return false;
                    }
                }
            }
            case SNOWMAN -> {
                if (checks.contains("SNOWMAN_DERPED") && le1 instanceof Snowman n1 && le2 instanceof Snowman n2) {
                    if (n1.isDerp() != n2.isDerp()) {
                        return false;
                    }
                }
            }
            case PIG -> {
                if (checks.contains("PIG_SADDLE") && le1 instanceof Pig p1 && le2 instanceof Pig p2) {
                    if (p1.hasSaddle() || p2.hasSaddle()) {
                        return false;
                    }
                }
            }
            case VILLAGER -> {
                if (checks.contains("VILLAGER_PROFESSION") && le1 instanceof Villager v1 && le2 instanceof Villager v2) {
                    if (v1.getProfession() != v2.getProfession()) {
                        return false;
                    }
                }
            }
            case SLIME, MAGMA_CUBE -> {
                if (checks.contains("SLIME_SIZE") && le1 instanceof Slime s1 && le2 instanceof Slime s2) {
                    if (s1.getSize() != s2.getSize()) {
                        return false;
                    }
                }
            }
            case HORSE -> {
                if (le1 instanceof Horse h1 && le2 instanceof Horse h2) {
                    if (checks.contains("VARIANT") && (h1.getColor() != h2.getColor() || h1.getStyle() != h2.getStyle())) {
                        return false;
                    }
                    if (checks.contains("HORSE_HAS_ARMOR") && (!isAir(h1.getInventory().getArmor()) || !isAir(h2.getInventory().getArmor()))) {
                        return false;
                    }
                }
                if (checks.contains("HORSE_HAS_SADDLE") && le1 instanceof AbstractHorse h1 && le2 instanceof AbstractHorse h2) {
                    if (!isAir(h1.getInventory().getSaddle()) || !isAir(h2.getInventory().getSaddle())) {
                        return false;
                    }
                }
                if (checks.contains("HORSE_JUMP") && le1 instanceof AbstractHorse h1 && le2 instanceof AbstractHorse h2) {
                    if (Double.compare(h1.getJumpStrength(), h2.getJumpStrength()) != 0) {
                        return false;
                    }
                }
            }
            case DONKEY, MULE -> {
                if (checks.contains("HORSE_CARRYING_CHEST") && le1 instanceof ChestedHorse h1 && le2 instanceof ChestedHorse h2) {
                    if (h1.isCarryingChest() || h2.isCarryingChest()) {
                        return false;
                    }
                }
                if (checks.contains("HORSE_HAS_SADDLE") && le1 instanceof AbstractHorse h1 && le2 instanceof AbstractHorse h2) {
                    if (!isAir(h1.getInventory().getSaddle()) || !isAir(h2.getInventory().getSaddle())) {
                        return false;
                    }
                }
                if (checks.contains("HORSE_JUMP") && le1 instanceof AbstractHorse h1 && le2 instanceof AbstractHorse h2) {
                    if (Double.compare(h1.getJumpStrength(), h2.getJumpStrength()) != 0) {
                        return false;
                    }
                }
            }
            case SKELETON_HORSE, ZOMBIE_HORSE -> {
                if (checks.contains("HORSE_HAS_SADDLE") && le1 instanceof AbstractHorse h1 && le2 instanceof AbstractHorse h2) {
                    if (!isAir(h1.getInventory().getSaddle()) || !isAir(h2.getInventory().getSaddle())) {
                        return false;
                    }
                }
                if (checks.contains("HORSE_JUMP") && le1 instanceof AbstractHorse h1 && le2 instanceof AbstractHorse h2) {
                    if (Double.compare(h1.getJumpStrength(), h2.getJumpStrength()) != 0) {
                        return false;
                    }
                }
            }
            case PUFFERFISH -> {
                if (checks.contains("PUFFERFISH_STATE") && le1 instanceof PufferFish f1 && le2 instanceof PufferFish f2) {
                    if (f1.getPuffState() != f2.getPuffState()) {
                        return false;
                    }
                }
            }
            case TROPICAL_FISH -> {
                if (le1 instanceof TropicalFish f1 && le2 instanceof TropicalFish f2) {
                    if (checks.contains("TROPICALFISH_PATTERN") && f1.getPattern() != f2.getPattern()) {
                        return false;
                    }
                    if (checks.contains("TROPICALFISH_BODY_COLOR") && f1.getBodyColor() != f2.getBodyColor()) {
                        return false;
                    }
                    if (checks.contains("TROPICALFISH_PATTERN_COLOR") && f1.getPatternColor() != f2.getPatternColor()) {
                        return false;
                    }
                }
            }
            case PHANTOM -> {
                if (checks.contains("PHANTOM_SIZE") && le1 instanceof Phantom p1 && le2 instanceof Phantom p2) {
                    if (p1.getSize() != p2.getSize()) {
                        return false;
                    }
                }
            }
            case FOX -> {
                if (checks.contains("FOX_TYPE") && le1 instanceof Fox f1 && le2 instanceof Fox f2) {
                    if (f1.getFoxType() != f2.getFoxType()) {
                        return false;
                    }
                }
            }
            case HOGLIN -> {
                if (checks.contains("HOGLIN_IMMUNE") && le1 instanceof Hoglin h1 && le2 instanceof Hoglin h2) {
                    if (h1.isImmuneToZombification() != h2.isImmuneToZombification()) {
                        return false;
                    }
                }
            }
            case PARROT -> {
                if (checks.contains("VARIANT") && le1 instanceof Parrot p1 && le2 instanceof Parrot p2) {
                    if (p1.getVariant() != p2.getVariant()) {
                        return false;
                    }
                }
            }
            case AXOLOTL -> {
                if (checks.contains("VARIANT") && le1 instanceof Axolotl a1 && le2 instanceof Axolotl a2) {
                    if (a1.getVariant() != a2.getVariant()) {
                        return false;
                    }
                }
            }
            case MUSHROOM_COW -> {
                if (checks.contains("VARIANT") && le1 instanceof MushroomCow m1 && le2 instanceof MushroomCow m2) {
                    if (m1.getVariant() != m2.getVariant()) {
                        return false;
                    }
                }
            }
            case RABBIT -> {
                if (checks.contains("VARIANT") && le1 instanceof Rabbit r1 && le2 instanceof Rabbit r2) {
                    if (r1.getRabbitType() != r2.getRabbitType()) {
                        return false;
                    }
                }
            }
            case CAT -> {
                if (checks.contains("VARIANT") && le1 instanceof Cat c1 && le2 instanceof Cat c2) {
                    if (c1.getCatType() != c2.getCatType()) {
                        return false;
                    }
                }
            }
            default -> {
                String typeName = type.name();
                if (typeName.equals("FROG")) {
                    if (checks.contains("VARIANT") && CompatibleEntity.FROG.isEntity(le1) && CompatibleEntity.FROG.isEntity(le2)) {
                        CompatibleFrog cf1 = new CompatibleFrog(le1);
                        CompatibleFrog cf2 = new CompatibleFrog(le2);
                        if (cf1.getVariant() != cf2.getVariant()) {
                            return false;
                        }
                    }
                } else if (typeName.equals("GOAT")) {
                    if (checks.contains("GOAT_HAS_HORNS")
                            && (!sameModernTrait(le1, le2, "hasLeftHorn") || !sameModernTrait(le1, le2, "hasRightHorn"))) {
                        return false;
                    }
                } else if (typeName.equals("TADPOLE")) {
                    if (checks.contains("TADPOLE_AGE") && !sameModernTrait(le1, le2, "getAge")) {
                        return false;
                    }
                } else if (typeName.equals("WARDEN")) {
                    if (checks.contains("WARDEN_ANGER_LEVEL") && !sameModernTrait(le1, le2, "getAnger")) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private static final java.util.Map<String, java.lang.reflect.Method> TRAIT_METHOD_CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.lang.reflect.Method NO_SUCH_METHOD_SENTINEL;

    static {
        try {
            NO_SUCH_METHOD_SENTINEL = MobSimilarityEvaluator.class.getDeclaredMethod("sentinel");
        } catch (NoSuchMethodException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static void sentinel() {
    }

    private static boolean sameModernTrait(LivingEntity first, LivingEntity second, String methodName) {
        try {
            Class<? extends Entity> type = first.getType().getEntityClass();
            String key = type.getName() + "#" + methodName;
            java.lang.reflect.Method method = TRAIT_METHOD_CACHE.computeIfAbsent(key, k -> {
                try {
                    return type.getMethod(methodName);
                } catch (NoSuchMethodException e) {
                    return NO_SUCH_METHOD_SENTINEL;
                }
            });
            if (method == NO_SUCH_METHOD_SENTINEL) {
                if (first.getType().name().equals("GOAT") && methodName.startsWith("has")) {
                    return true;
                }
                throw new IllegalStateException("Cannot find " + first.getType() + " trait " + methodName);
            }
            return Objects.equals(method.invoke(first), method.invoke(second));
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot compare " + first.getType() + " trait " + methodName, exception);
        }
    }

    private static boolean hasSameEquipment(LivingEntity e1, LivingEntity e2, MobConfig mobConfig) {
        EntityEquipment eq1 = e1.getEquipment();
        EntityEquipment eq2 = e2.getEquipment();
        if (eq1 == null && eq2 == null) {
            return true;
        }
        if (eq1 == null || eq2 == null) {
            return false;
        }

        return !hasProtectedEquipment(eq1, mobConfig) && !hasProtectedEquipment(eq2, mobConfig);
    }

    private static boolean hasProtectedEquipment(EntityEquipment equipment, MobConfig mobConfig) {
        return isProtectedHeldItem(equipment.getItemInMainHand(), mobConfig) || isProtectedHeldItem(equipment.getItemInOffHand(), mobConfig)
                || !isAir(equipment.getHelmet()) || !isAir(equipment.getChestplate())
                || !isAir(equipment.getLeggings()) || !isAir(equipment.getBoots());
    }

    private static boolean isProtectedHeldItem(ItemStack item, MobConfig mobConfig) {
        return !isAir(item) && (!mobConfig.isWeaponsArentEquipment() || !item.getEnchantments().isEmpty());
    }

    public static boolean isAir(ItemStack stack) {
        return stack == null || stack.getType() == Material.AIR;
    }
}
