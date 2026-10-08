package net.vortexdevelopment.ultimatestacker.loot;

import lombok.Data;
import lombok.NoArgsConstructor;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlId;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@YamlItem
public class LootEntry {

    @YamlId
    private String id;

    @Key("Type")
    private String type; // minecraft:item, minecraft:loot_table, etc.

    @Key("Name")
    private String name; // e.g., minecraft:rotten_flesh (vanilla import / fallback when Item is empty)

    @Key("Weight")
    private double weight = 1.0;

    @Key("Quality")
    private int quality = 0;

    @Key("Min")
    private int minAmount = 1;

    @Key("Max")
    private int maxAmount = 1;

    @Key("Looting Min")
    private int lootingMin = 0;

    @Key("Looting Max")
    private int lootingMax = 0;

    @Key("Use Vanilla Looting")
    private boolean useVanillaLooting = true;

    @Key("Conditions")
    private List<String> conditions = new ArrayList<>();

    @Key("Child Loot ID")
    private String childLootId;

    @Key("Guaranteed Child Drop")
    private boolean guaranteedChildDrop = false;

    @Key("Min Child Drops")
    private int minChildDrops = 1;

    @Key("Max Child Drops")
    private int maxChildDrops = 1;

    @Key("Child Loot")
    private LootTable childLoot;

    @Key("Chance")
    private double chance = 1.0;

    @Key("Looting Chance Bonus")
    private double lootingChanceBonus = 0.0;

    @Key("Ominous Bottle Amplifier")
    private Integer ominousBottleAmplifier;

    @Key("Min Stack Size")
    private int minStackSize = 1;

    @Key("Per Stack Scaling")
    private boolean perStackScaling = false;

    private transient boolean shouldSmelt = false;

    /**
     * Persisted drop sample; Vinject serializes the full Bukkit {@link ItemStack} (meta, name, enchantments, etc.).
     * Call {@link net.vortexdevelopment.ultimatestacker.api.modules.loot.LootManager#saveLootTables()} after changing it so the file updates.
     */
    @Key("Item")
    private ItemStack itemStack;

    public double getDropChance() {
        return chance;
    }

    /** Alias for {@link #setItemStack(ItemStack)} (GUI / API). */
    public void setItem(ItemStack stack) {
        this.itemStack = stack;
    }

    /**
     * Resolved stack for drops: clones {@link #itemStack} when set; otherwise builds a plain stack from {@link #name}
     * (vanilla loot import). Applies {@link #ominousBottleAmplifier} when relevant.
     */
    public ItemStack getItem() {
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

    private void applyOminousBottleAmplifier(ItemStack base) {
        if (ominousBottleAmplifier == null) {
            return;
        }
        try {
            Class<?> ominousBottleMetaClass = Class.forName("org.bukkit.inventory.meta.OminousBottleMeta");
            if (ominousBottleMetaClass.isInstance(base.getItemMeta())) {
                ItemMeta meta = base.getItemMeta();
                Method setAmplifierMethod = ominousBottleMetaClass.getMethod("setAmplifier", int.class);
                setAmplifierMethod.invoke(meta, ominousBottleAmplifier);
                base.setItemMeta(meta);
            }
        } catch (ClassNotFoundException ignored) {
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean hasCondition(DropCondition condition) {
        return conditions.contains(condition.name());
    }

    public boolean hasCondition(String condition) {
        return conditions.contains(condition);
    }

    public void addCondition(DropCondition condition) {
        addCondition(condition.name());
    }

    public void addCondition(String condition) {
        if (!conditions.contains(condition)) {
            conditions.add(condition);
        }
    }

    public void removeCondition(DropCondition condition) {
        removeCondition(condition.name());
    }

    public void removeCondition(String condition) {
        conditions.remove(condition);
    }

    private static List<Material> MUSIC_DISCS = null;

    private static Material getRandomMusicDisc() {
        if (MUSIC_DISCS == null) {
            MUSIC_DISCS = new ArrayList<>();
            for (Material mat : Material.values()) {
                if (mat.isItem() && (mat.name().startsWith("MUSIC_DISC_") || mat.name().startsWith("RECORD_"))) {
                    MUSIC_DISCS.add(mat);
                }
            }
        }
        if (MUSIC_DISCS.isEmpty()) {
            return Material.AIR;
        }
        return MUSIC_DISCS.get(new java.util.Random().nextInt(MUSIC_DISCS.size()));
    }
}
