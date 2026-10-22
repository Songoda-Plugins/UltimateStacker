package com.songoda.ultimatestacker.stack.entity.breed;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Cat;
import org.bukkit.entity.Donkey;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Horse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Llama;
import org.bukkit.entity.Mule;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Wolf;
import org.bukkit.inventory.ItemStack;

import java.util.EnumSet;
import java.util.Set;

/**
 * Detects whether an item can be used to breed a mob (for split-breed logic).
 */
public final class AnimalBreedItems {

    private static final Set<Material> WOLF_MEATS = EnumSet.of(
            Material.BEEF, Material.COOKED_BEEF,
            Material.PORKCHOP, Material.COOKED_PORKCHOP,
            Material.MUTTON, Material.COOKED_MUTTON,
            Material.CHICKEN, Material.COOKED_CHICKEN,
            Material.RABBIT, Material.COOKED_RABBIT,
            Material.ROTTEN_FLESH,
            Material.COD, Material.COOKED_COD,
            Material.SALMON, Material.COOKED_SALMON,
            Material.TROPICAL_FISH,
            Material.PUFFERFISH
    );

    private AnimalBreedItems() {
    }

    public static boolean isBreedItem(LivingEntity entity, ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return false;
        }
        if (entity instanceof Animals animals) {
            try {
                Object r = Animals.class.getMethod("isBreedItem", ItemStack.class).invoke(animals, item);
                if (r instanceof Boolean b) {
                    return b;
                }
            } catch (NoSuchMethodException ignored) {
                // Older API: fall through
            } catch (Exception ignored) {
                // Reflection failed; use legacy table instead of failing closed
            }
        }
        return legacyIsBreedItem(entity, item.getType());
    }

    private static boolean legacyIsBreedItem(LivingEntity entity, Material mat) {
        EntityType type = entity.getType();

        if (entity instanceof Wolf wolf) {
            if (!wolf.isTamed()) {
                return false;
            }
            return WOLF_MEATS.contains(mat);
        }

        if (entity instanceof Cat cat) {
            if (!cat.isTamed()) {
                return false;
            }
            return mat == Material.COD || mat == Material.SALMON;
        }

        if (entity instanceof Horse || entity instanceof Donkey || entity instanceof Mule) {
            return mat == Material.GOLDEN_APPLE || mat == Material.GOLDEN_CARROT;
        }

        if (entity instanceof Llama) {
            return mat == Material.HAY_BLOCK;
        }

        if (entity instanceof Tameable) {
            return false;
        }

        return switch (type) {
            case COW, MUSHROOM_COW, GOAT -> mat == Material.WHEAT;
            case SHEEP -> mat == Material.WHEAT;
            case PIG -> mat == Material.CARROT || mat == Material.POTATO || mat == Material.BEETROOT;
            case CHICKEN -> mat == Material.WHEAT_SEEDS || mat == Material.BEETROOT_SEEDS
                    || mat == Material.MELON_SEEDS || mat == Material.PUMPKIN_SEEDS;
            case RABBIT -> mat == Material.CARROT || mat == Material.GOLDEN_CARROT || mat == Material.DANDELION;
            case FOX -> mat == Material.SWEET_BERRIES;
            case PANDA -> mat == Material.BAMBOO;
            case BEE -> Tag.SMALL_FLOWERS.isTagged(mat);
            case TURTLE -> mat == Material.SEAGRASS;
            case HOGLIN -> mat == Material.CRIMSON_FUNGUS;
            case STRIDER -> mat == Material.WARPED_FUNGUS;
            case AXOLOTL -> mat == Material.TROPICAL_FISH_BUCKET;
            case OCELOT -> mat == Material.COD || mat == Material.SALMON;
            default -> false;
        };
    }
}
