package com.songoda.ultimatestacker.api.modules.loot.entry;

import com.songoda.ultimatestacker.api.modules.loot.LootTable;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A configurable entry in an entity loot table.
 * <p>
 * Changes to entries are persisted when {@link com.songoda.ultimatestacker.api.modules.loot.LootManager#saveLootTables()}
 * is called.
 */
public interface LootEntry {

    /**
     * @return stable identifier used by this table to reference the entry
     */
    @Nullable String getId();

    /**
     * @param id stable entry identifier
     */
    void setId(@Nullable String id);

    /**
     * @return loot entry type, such as {@code minecraft:item}
     */
    @Nullable String getType();

    /**
     * @param type loot entry type
     */
    void setType(@Nullable String type);

    /**
     * @return item name or fallback resource identifier
     */
    @Nullable String getName();

    /**
     * @param name item name or fallback resource identifier
     */
    void setName(@Nullable String name);

    /**
     * @return relative selection weight
     */
    double getWeight();

    /**
     * @param weight relative selection weight
     */
    void setWeight(double weight);

    /**
     * @return quality modifier applied by the loot context
     */
    int getQuality();

    /**
     * @param quality quality modifier applied by the loot context
     */
    void setQuality(int quality);

    /**
     * @return minimum amount dropped
     */
    int getMinAmount();

    /**
     * @param amount minimum amount dropped
     */
    void setMinAmount(int amount);

    /**
     * @return maximum amount dropped
     */
    int getMaxAmount();

    /**
     * @param amount maximum amount dropped
     */
    void setMaxAmount(int amount);

    /**
     * @return minimum looting bonus amount
     */
    int getLootingMin();

    /**
     * @param amount minimum looting bonus amount
     */
    void setLootingMin(int amount);

    /**
     * @return maximum looting bonus amount
     */
    int getLootingMax();

    /**
     * @param amount maximum looting bonus amount
     */
    void setLootingMax(int amount);

    /**
     * @return whether vanilla looting behavior is applied
     */
    boolean isUseVanillaLooting();

    /**
     * @param useVanillaLooting whether vanilla looting behavior is applied
     */
    void setUseVanillaLooting(boolean useVanillaLooting);

    /**
     * @return mutable list of condition identifiers for this entry
     */
    @NotNull List<String> getConditions();

    /**
     * @param conditions condition identifiers for this entry
     */
    void setConditions(@NotNull List<String> conditions);

    /**
     * @param condition condition identifier
     * @return whether the condition is present
     */
    boolean hasCondition(@NotNull String condition);

    /**
     * @param condition condition identifier to add
     */
    void addCondition(@NotNull String condition);

    /**
     * @param condition condition identifier to remove
     */
    void removeCondition(@NotNull String condition);

    /**
     * @return referenced child table identifier
     */
    @Nullable String getChildLootId();

    /**
     * @param childLootId referenced child table identifier
     */
    void setChildLootId(@Nullable String childLootId);

    /**
     * @return inline child table, if configured
     */
    @Nullable LootTable getChildLoot();

    /**
     * @param childLoot inline child table
     */
    void setChildLoot(@Nullable LootTable childLoot);

    /**
     * @return whether child loot must always be selected
     */
    boolean isGuaranteedChildDrop();

    /**
     * @param guaranteedChildDrop whether child loot must always be selected
     */
    void setGuaranteedChildDrop(boolean guaranteedChildDrop);

    /**
     * @return minimum number of child table rolls
     */
    int getMinChildDrops();

    /**
     * @param amount minimum number of child table rolls
     */
    void setMinChildDrops(int amount);

    /**
     * @return maximum number of child table rolls
     */
    int getMaxChildDrops();

    /**
     * @param amount maximum number of child table rolls
     */
    void setMaxChildDrops(int amount);

    /**
     * @return probability of this entry being selected
     */
    double getChance();

    /**
     * @param chance probability of this entry being selected
     */
    void setChance(double chance);

    /**
     * @return additional chance per looting level
     */
    double getLootingChanceBonus();

    /**
     * @param bonus additional chance per looting level
     */
    void setLootingChanceBonus(double bonus);

    /**
     * @return ominous bottle amplifier, when applicable
     */
    @Nullable Integer getOminousBottleAmplifier();

    /**
     * @param amplifier ominous bottle amplifier
     */
    void setOminousBottleAmplifier(@Nullable Integer amplifier);

    /**
     * @return minimum represented stack size required for this entry
     */
    int getMinStackSize();

    /**
     * @param size minimum represented stack size required for this entry
     */
    void setMinStackSize(int size);

    /**
     * @return whether drop amount scales per represented stack
     */
    boolean isPerStackScaling();

    /**
     * @param perStackScaling whether drop amount scales per represented stack
     */
    void setPerStackScaling(boolean perStackScaling);

    /**
     * @return whether this entry's drops are cooked by fire effects
     */
    boolean isShouldSmelt();

    /**
     * @param shouldSmelt whether this entry's drops are cooked by fire effects
     */
    void setShouldSmelt(boolean shouldSmelt);

    /**
     * @return configured item sample, or {@code null} when the entry uses its name
     */
    @Nullable ItemStack getItemStack();

    /**
     * @param itemStack configured item sample
     */
    void setItemStack(@Nullable ItemStack itemStack);

    /**
     * Returns the configured drop chance.
     *
     * @return chance from zero to one
     */
    default double getDropChance() {
        return getChance();
    }

    /**
     * Returns a resolved item stack for this entry.
     *
     * @return a copy of the configured item, or an empty fallback stack
     */
    @NotNull ItemStack getItem();
}
