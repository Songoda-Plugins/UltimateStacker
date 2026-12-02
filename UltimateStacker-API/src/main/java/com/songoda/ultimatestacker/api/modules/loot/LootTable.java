package com.songoda.ultimatestacker.api.modules.loot;

import com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Public identifier contract for a configured entity loot table.
 */
public interface LootTable {
    /**
     * Returns the unique configuration identifier of this table.
     *
     * @return table identifier
     */
    @NotNull String getId();

    /**
     * Returns the Bukkit entity type represented by this table identifier, when it has one.
     *
     * @return entity type, or {@code null} for variant-specific and custom tables
     */
    @Nullable EntityType getEntityTypeEnum();

    /**
     * Returns the entries in this table, including entries contained in loot pools.
     *
     * @return table entries
     */
    @NotNull List<? extends LootEntry> getEntries();

    /**
     * Adds an entry to this table.
     *
     * @param entry entry to add
     */
    void addEntry(@NotNull LootEntry entry);

    /**
     * Removes an entry from this table.
     *
     * @param entry entry to remove
     */
    void removeEntry(@NotNull LootEntry entry);

    /**
     * Returns whether this table contains no configured loot, experience, or roll settings.
     *
     * @return {@code true} when the table is empty
     */
    boolean isEmpty();

    /**
     * @return configured minimum experience, or {@code null} to use the default
     */
    @Nullable Integer getExpMin();

    /**
     * @param expMin configured minimum experience, or {@code null} for the default
     */
    void setExpMin(@Nullable Integer expMin);

    /**
     * @return configured maximum experience, or {@code null} to use the default
     */
    @Nullable Integer getExpMax();

    /**
     * @param expMax configured maximum experience, or {@code null} for the default
     */
    void setExpMax(@Nullable Integer expMax);

    /**
     * @return configured minimum rolls, or {@code null} to roll all entries
     */
    @Nullable Integer getRollsMin();

    /**
     * @param rollsMin configured minimum rolls, or {@code null} to roll all entries
     */
    void setRollsMin(@Nullable Integer rollsMin);

    /**
     * @return configured maximum rolls, or {@code null} to roll all entries
     */
    @Nullable Integer getRollsMax();

    /**
     * @param rollsMax configured maximum rolls, or {@code null} to roll all entries
     */
    void setRollsMax(@Nullable Integer rollsMax);
}

