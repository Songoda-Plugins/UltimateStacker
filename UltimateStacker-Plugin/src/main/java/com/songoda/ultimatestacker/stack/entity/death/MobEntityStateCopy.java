package com.songoda.ultimatestacker.stack.entity.death;

import com.songoda.core.compatibility.entity.CompatibleEntity;
import com.songoda.core.compatibility.entity.impl.CompatibleFrog;
import com.songoda.ultimatestacker.api.common.Keys;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Axolotl;
import org.bukkit.entity.Cat;
import org.bukkit.entity.ChestedHorse;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Hoglin;
import org.bukkit.entity.Fox;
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

/**
 * Copies mob traits and selected PDC keys between entities (stack splits, death survivors, etc.).
 */
public final class MobEntityStateCopy {

    private MobEntityStateCopy() {
    }

    public static void copyEntityAttributes(LivingEntity source, LivingEntity target) {
        target.setAI(source.hasAI());
        if (source instanceof Zombie s && target instanceof Zombie t) {
            t.setBaby(s.isBaby());
        }
        if (source instanceof Pig s && target instanceof Pig t) {
            t.setSaddle(s.hasSaddle());
        }
        if (source instanceof ChestedHorse s && target instanceof ChestedHorse t) {
            t.setCarryingChest(s.isCarryingChest());
        }
        if (source instanceof AbstractHorse s && target instanceof AbstractHorse t) {
            t.setJumpStrength(s.getJumpStrength());
            t.getInventory().setSaddle(cloneItem(s.getInventory().getSaddle()));
        }
        if (source instanceof Villager s && target instanceof Villager t) {
            t.setProfession(s.getProfession());
        }
        if (source instanceof Phantom s && target instanceof Phantom t) {
            t.setSize(s.getSize());
        }
        if (source instanceof PufferFish s && target instanceof PufferFish t) {
            t.setPuffState(s.getPuffState());
        }
        if (source instanceof TropicalFish s && target instanceof TropicalFish t) {
            t.setPattern(s.getPattern());
            t.setBodyColor(s.getBodyColor());
            t.setPatternColor(s.getPatternColor());
        }
        if (source instanceof Fox s && target instanceof Fox t) {
            t.setFoxType(s.getFoxType());
        }
        if (source instanceof Hoglin s && target instanceof Hoglin t) {
            t.setImmuneToZombification(s.isImmuneToZombification());
        }
        copyModernTraits(source, target);
        if (source instanceof Colorable s && target instanceof Colorable t) {
            t.setColor(s.getColor());
        }
        if (source instanceof Ageable s && target instanceof Ageable t) {
            t.setAge(s.getAge());
            t.setAgeLock(s.getAgeLock());
        }
        if (source instanceof Sheep s && target instanceof Sheep t) {
            t.setSheared(s.isSheared());
            t.setColor(s.getColor());
        }
        if (source instanceof Wolf s && target instanceof Wolf t) {
            t.setCollarColor(s.getCollarColor());
        }
        if (source instanceof Llama s && target instanceof Llama t) {
            t.setColor(s.getColor());
            t.setStrength(s.getStrength());
        }
        if (source instanceof Horse s && target instanceof Horse t) {
            t.setColor(s.getColor());
            t.setStyle(s.getStyle());
            t.getInventory().setArmor(cloneItem(s.getInventory().getArmor()));
        }
        if (source instanceof Rabbit s && target instanceof Rabbit t) {
            t.setRabbitType(s.getRabbitType());
        }
        if (source instanceof Cat s && target instanceof Cat t) {
            t.setCatType(s.getCatType());
        }
        if (source instanceof Parrot s && target instanceof Parrot t) {
            t.setVariant(s.getVariant());
        }
        if (source instanceof Axolotl s && target instanceof Axolotl t) {
            t.setVariant(s.getVariant());
        }
        if (CompatibleEntity.FROG.isEntity(source) && CompatibleEntity.FROG.isEntity(target)) {
            CompatibleFrog s = new CompatibleFrog(source);
            CompatibleFrog t = new CompatibleFrog(target);
            t.setVariant(s.getVariant());
        }
        if (source instanceof MushroomCow s && target instanceof MushroomCow t) {
            t.setVariant(s.getVariant());
        }
        if (source instanceof Slime s && target instanceof Slime t) {
            t.setSize(s.getSize());
        }
        if (source instanceof Snowman s && target instanceof Snowman t) {
            t.setDerp(s.isDerp());
        }
        if (source instanceof Tameable s && target instanceof Tameable t) {
            t.setTamed(s.isTamed());
            if (s.isTamed() && s.getOwner() != null) {
                t.setOwner(s.getOwner());
            }
        }
        copyEquipment(source.getEquipment(), target.getEquipment());
        target.customName(source.customName());
        target.setCustomNameVisible(source.isCustomNameVisible());
    }

    private static void copyModernTraits(LivingEntity source, LivingEntity target) {
        switch (source.getType().name()) {
            case "GOAT" -> {
                copyModernTrait(source, target, "hasLeftHorn", "setLeftHorn", boolean.class, true);
                copyModernTrait(source, target, "hasRightHorn", "setRightHorn", boolean.class, true);
            }
            case "TADPOLE" -> copyModernTrait(source, target, "getAge", "setAge", int.class, false);
            case "WARDEN" -> copyModernTrait(source, target, "getAnger", "setAnger", int.class, false);
            default -> {
            }
        }
    }

    private static void copyModernTrait(LivingEntity source, LivingEntity target, String getter, String setter, Class<?> valueType, boolean absentOnOlderServers) {
        try {
            Class<?> type = source.getType().getEntityClass();
            Object value = type.getMethod(getter).invoke(source);
            type.getMethod(setter, valueType).invoke(target, value);
        } catch (NoSuchMethodException exception) {
            if (!absentOnOlderServers) {
                throw new IllegalStateException("Cannot copy " + source.getType() + " trait " + getter, exception);
            }
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot copy " + source.getType() + " trait " + getter, exception);
        }
    }

    private static void copyEquipment(EntityEquipment source, EntityEquipment target) {
        if (source == null || target == null) {
            return;
        }

        target.setItemInMainHand(cloneItem(source.getItemInMainHand()));
        target.setItemInOffHand(cloneItem(source.getItemInOffHand()));
        target.setHelmet(cloneItem(source.getHelmet()));
        target.setChestplate(cloneItem(source.getChestplate()));
        target.setLeggings(cloneItem(source.getLeggings()));
        target.setBoots(cloneItem(source.getBoots()));
        target.setItemInMainHandDropChance(source.getItemInMainHandDropChance());
        target.setItemInOffHandDropChance(source.getItemInOffHandDropChance());
        target.setHelmetDropChance(source.getHelmetDropChance());
        target.setChestplateDropChance(source.getChestplateDropChance());
        target.setLeggingsDropChance(source.getLeggingsDropChance());
        target.setBootsDropChance(source.getBootsDropChance());
    }

    private static ItemStack cloneItem(ItemStack item) {
        return item == null ? null : item.clone();
    }

    public static void copyPersistentData(Entity source, Entity target) {
        var sourcePdc = source.getPersistentDataContainer();
        var targetPdc = target.getPersistentDataContainer();

        if (sourcePdc.has(Keys.CUSTOM_LOOT_TABLE, PersistentDataType.STRING)) {
            targetPdc.set(Keys.CUSTOM_LOOT_TABLE, PersistentDataType.STRING, sourcePdc.get(Keys.CUSTOM_LOOT_TABLE, PersistentDataType.STRING));
        }
        if (sourcePdc.has(Keys.SPAWNER_MOB, PersistentDataType.BYTE)) {
            targetPdc.set(Keys.SPAWNER_MOB, PersistentDataType.BYTE, sourcePdc.get(Keys.SPAWNER_MOB, PersistentDataType.BYTE));
        }
        if (sourcePdc.has(Keys.SPAWN_REASON, PersistentDataType.STRING)) {
            targetPdc.set(Keys.SPAWN_REASON, PersistentDataType.STRING, sourcePdc.get(Keys.SPAWN_REASON, PersistentDataType.STRING));
        }
        if (sourcePdc.has(Keys.CUSTOM_NAMED, PersistentDataType.BYTE)) {
            targetPdc.set(Keys.CUSTOM_NAMED, PersistentDataType.BYTE, sourcePdc.get(Keys.CUSTOM_NAMED, PersistentDataType.BYTE));
        }
    }
}
