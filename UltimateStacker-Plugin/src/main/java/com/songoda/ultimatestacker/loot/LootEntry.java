package com.songoda.ultimatestacker.loot;

import lombok.Data;
import lombok.NoArgsConstructor;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlId;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

@Data
@NoArgsConstructor
@YamlItem
public class LootEntry implements com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry {

    private static final List<Material> MUSIC_DISCS = Arrays.stream(Material.values())
            .filter(Material::isItem)
            .filter(material -> material.name().startsWith("MUSIC_DISC_") || material.name().startsWith("RECORD_"))
            .toList();
    @YamlId
    private String id;

    @Key("Type")
    @NewLineAfter
    private String type; // minecraft:item, minecraft:loot_table, etc.

    @Key("Name")
    @NewLineAfter
    private String name; // e.g., minecraft:rotten_flesh (vanilla import / fallback when Item is empty)

    @Key("Weight")
    @NewLineAfter
    private double weight = 1.0;

    @Key("Quality")
    @NewLineAfter
    private int quality = 0;

    @Key("Min")
    @NewLineAfter
    private int minAmount = 1;

    @Key("Max")
    @NewLineAfter
    private int maxAmount = 1;

    @Key("Looting Min")
    @NewLineAfter
    private int lootingMin = 0;

    @Key("Looting Max")
    @NewLineAfter
    private int lootingMax = 0;

    @Key("Use Vanilla Looting")
    @NewLineAfter
    private boolean useVanillaLooting = true;

    @Key("Conditions")
    @NewLineAfter
    private List<String> conditions = new ArrayList<>();

    @Key("Condition Expressions")
    @NewLineAfter
    private List<LootCondition> conditionExpressions = new ArrayList<>();

    @Key("Child Loot ID")
    @NewLineAfter
    private String childLootId;

    @Key("Guaranteed Child Drop")
    @NewLineAfter
    private boolean guaranteedChildDrop = false;

    @Key("Min Child Drops")
    @NewLineAfter
    private int minChildDrops = 1;

    @Key("Max Child Drops")
    @NewLineAfter
    private int maxChildDrops = 1;

    @Key("Child Loot")
    @NewLineAfter
    private LootTable childLoot;

    @Key("Chance")
    @NewLineAfter
    private double chance = 1.0;

    @Key("Looting Chance Bonus")
    @NewLineAfter
    private double lootingChanceBonus = 0.0;

    @Key("Ominous Bottle Amplifier")
    @NewLineAfter
    private Integer ominousBottleAmplifier;

    @Key("Min Stack Size")
    @NewLineAfter
    private int minStackSize = 1;

    @Key("Per Stack Scaling")
    @NewLineAfter
    private boolean perStackScaling = false;

    private transient boolean shouldSmelt = false;
    /**
     * Persisted drop sample; Vinject serializes the full Bukkit {@link ItemStack} (meta, name, enchantments, etc.).
     * Call {@link com.songoda.ultimatestacker.api.modules.loot.LootManager#saveLootTables()} after changing it so the file updates.
     */
    @Key("Item")
    @NewLineAfter
    private ItemStack itemStack;

    private static Material getRandomMusicDisc() {
        if (MUSIC_DISCS.isEmpty()) {
            return Material.AIR;
        }
        return MUSIC_DISCS.get(ThreadLocalRandom.current().nextInt(MUSIC_DISCS.size()));
    }

    private static LootEntry copyEntry(com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry source) {
        LootEntry copy = new LootEntry();
        copy.setId(source.getId());
        copy.setType(source.getType());
        copy.setName(source.getName());
        copy.setWeight(source.getWeight());
        copy.setQuality(source.getQuality());
        copy.setMinAmount(source.getMinAmount());
        copy.setMaxAmount(source.getMaxAmount());
        copy.setLootingMin(source.getLootingMin());
        copy.setLootingMax(source.getLootingMax());
        copy.setUseVanillaLooting(source.isUseVanillaLooting());
        copy.setConditions(new ArrayList<>(source.getConditions()));
        copy.setChildLootId(source.getChildLootId());
        copy.setChildLoot(source.getChildLoot());
        copy.setGuaranteedChildDrop(source.isGuaranteedChildDrop());
        copy.setMinChildDrops(source.getMinChildDrops());
        copy.setMaxChildDrops(source.getMaxChildDrops());
        copy.setChance(source.getChance());
        copy.setLootingChanceBonus(source.getLootingChanceBonus());
        copy.setOminousBottleAmplifier(source.getOminousBottleAmplifier());
        copy.setMinStackSize(source.getMinStackSize());
        copy.setPerStackScaling(source.isPerStackScaling());
        copy.setShouldSmelt(source.isShouldSmelt());
        copy.setItemStack(source.getItemStack());
        return copy;
    }

    public double getDropChance() {
        return chance;
    }

    /**
     * Resolved stack for drops: clones {@link #itemStack} when set; otherwise builds a plain stack from {@link #name}
     * (vanilla loot import). Applies {@link #ominousBottleAmplifier} when relevant.
     */
    public @NotNull ItemStack getItem() {
        ItemStack base = null;
        if (itemStack != null) {
            try {
                base = itemStack.clone();
            } catch (Exception e) {
                base = null;
            }
        }
        if (base == null && name != null) {
            String matName = name.replace("minecraft:", "");
            if ("CREEPER_DROP_MUSIC_DISCS".equalsIgnoreCase(matName)) {
                base = new ItemStack(getRandomMusicDisc());
            } else {
                Material material = Material.matchMaterial(matName);
                if (material != null) {
                    base = new ItemStack(material);
                }
            }
        }

        if (base == null) {
            base = new ItemStack(Material.AIR);
        }

        applyOminousBottleAmplifier(base);
        return base;
    }

    /**
     * Alias for {@link #setItemStack(ItemStack)} (GUI / API).
     */
    public void setItem(ItemStack stack) {
        this.itemStack = stack;
    }

    @Override
    public void setChildLoot(com.songoda.ultimatestacker.api.modules.loot.LootTable childLoot) {
        if (childLoot == null) {
            this.childLoot = null;
            return;
        }
        LootTable copy = new LootTable(childLoot.getId());
        copy.setExpMin(childLoot.getExpMin());
        copy.setExpMax(childLoot.getExpMax());
        copy.setRollsMin(childLoot.getRollsMin());
        copy.setRollsMax(childLoot.getRollsMax());
        for (com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry entry : childLoot.getEntries()) {
            copy.addEntry(entry instanceof LootEntry lootEntry ? lootEntry : copyEntry(entry));
        }
        this.childLoot = copy;
    }

    private void applyOminousBottleAmplifier(ItemStack base) {
        if (ominousBottleAmplifier == null) {
            return;
        }
        try {
            Class<?> ominousBottleMetaClass = Class.forName("org.bukkit.inventory.meta.OminousBottleMeta");
            ItemMeta meta = base.getItemMeta();
            if (ominousBottleMetaClass.isInstance(meta)) {
                Method setAmplifierMethod = ominousBottleMetaClass.getMethod("setAmplifier", int.class);
                setAmplifierMethod.invoke(meta, ominousBottleAmplifier);
                base.setItemMeta(meta);
            }
        } catch (ClassNotFoundException ignored) {
        } catch (ReflectiveOperationException | SecurityException exception) {
            org.bukkit.Bukkit.getLogger().log(Level.WARNING, "Could not apply the ominous bottle loot amplifier", exception);
        }
    }

    public boolean hasCondition(DropCondition condition) {
        return conditions.contains(condition.name());
    }

    public boolean hasCondition(@NotNull String condition) {
        return conditions.contains(condition);
    }

    public void addCondition(DropCondition condition) {
        addCondition(condition.name());
    }

    public void addCondition(@NotNull String condition) {
        if (!conditions.contains(condition)) {
            conditions.add(condition);
        }
    }

    public void removeCondition(DropCondition condition) {
        removeCondition(condition.name());
    }

    public void removeCondition(@NotNull String condition) {
        conditions.remove(condition);
    }
}
