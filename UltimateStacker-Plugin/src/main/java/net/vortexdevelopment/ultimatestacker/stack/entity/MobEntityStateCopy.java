package net.vortexdevelopment.ultimatestacker.stack.entity;

import com.songoda.core.compatibility.entity.CompatibleEntity;
import com.songoda.core.compatibility.entity.impl.CompatibleFrog;
import net.vortexdevelopment.ultimatestacker.api.common.Keys;
import org.bukkit.entity.Axolotl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Wolf;
import org.bukkit.material.Colorable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.entity.Ageable;

/**
 * Copies mob traits and selected PDC keys between entities (stack splits, death survivors, etc.).
 */
public final class MobEntityStateCopy {

    private MobEntityStateCopy() {}

    public static void copyEntityAttributes(LivingEntity source, LivingEntity target) {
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
