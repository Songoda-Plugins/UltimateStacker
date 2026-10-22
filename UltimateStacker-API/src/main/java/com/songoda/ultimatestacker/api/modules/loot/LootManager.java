package com.songoda.ultimatestacker.api.modules.loot;

import com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * Service for looking up, editing, saving, and evaluating entity loot tables.
 */
public interface LootManager {

    /**
     * Returns the configured table for an entity type.
     *
     * @param entityType type whose table is requested
     * @return the configured table, creating one when needed
     * @apiNote The returned table is a mutable editor model. Its changes are published to loot generation when
     * {@link #saveLootTables()} completes. Folia callers should avoid editing the same model concurrently
     * from multiple region threads.
     */
    @NotNull LootTable getLootTable(@NotNull EntityType entityType);

    /**
     * Gets the loot table for the given entity, accounting for variants (like sheep color).
     *
     * @param entity The entity.
     * @return the matching table, creating one if necessary
     * @apiNote On Folia, call this method from the owning region of the entity.
     * @apiNote The returned table is a mutable editor model. Its changes are published to loot generation when
     * {@link #saveLootTables()} completes. Folia callers should avoid editing the same model concurrently
     * from multiple region threads.
     */
    @NotNull LootTable getLootTable(@NotNull Entity entity);

    /**
     * Gets the loot table for the given ID.
     *
     * @param id The ID of the loot table.
     * @return the table for the ID, or {@code null} when tables are unavailable
     * @apiNote The returned table is a mutable editor model. Its changes are published to loot generation when
     * {@link #saveLootTables()} completes. Folia callers should avoid editing the same model concurrently
     * from multiple region threads.
     */
    @Nullable LootTable getLootTable(@NotNull String id);

    /**
     * Sets the loot table for the given entity type.
     *
     * @param entityType entity type whose table should be replaced
     * @param lootTable  table to associate with the entity type
     */
    void setLootTable(@NotNull EntityType entityType, @NotNull LootTable lootTable);

    /**
     * Adds a loot entry to the loot table for the given entity type.
     *
     * @param entityType entity type whose table receives the entry
     * @param entry      loot entry to add
     */
    void addLootEntry(@NotNull EntityType entityType, @NotNull LootEntry entry);

    /**
     * Adds a loot entry to the loot table with the given ID.
     *
     * @param tableId ID of the table to update
     * @param entry   loot entry to add
     */
    void addLootEntry(@NotNull String tableId, @NotNull LootEntry entry);

    /**
     * Removes a loot entry from the loot table for the given entity type.
     *
     * @param entityType entity type whose table is updated
     * @param entry      loot entry to remove
     */
    void removeLootEntry(@NotNull EntityType entityType, @NotNull LootEntry entry);

    /**
     * Removes a loot entry from the loot table with the given ID.
     *
     * @param tableId ID of the table to update
     * @param entry   loot entry to remove
     */
    void removeLootEntry(@NotNull String tableId, @NotNull LootEntry entry);

    /**
     * Generates loot from the configured table and inputs in the context.
     *
     * @param context entity or entity type, represented stack amount, and optional kill context
     * @return generated item stacks and their total amounts
     * @apiNote For a live entity context on Folia, call this method from that entity's owning region.
     */
    @NotNull Map<ItemStack, BigInteger> generateLoot(@NotNull LootContext context);

    /**
     * Calculates the experience to drop using the entity type and stack amount in the context.
     * A loot table's experience range overrides the vanilla amount. Otherwise, the supplied
     * death-event experience is multiplied by the represented stack amount.
     *
     * @param context entity or entity type, represented stack amount, and optional vanilla death-event experience
     * @return total experience to award
     * @apiNote For a live entity context on Folia, call this method from that entity's owning region.
     */
    @NotNull BigInteger generateExp(@NotNull LootContext context);


    /**
     * Gets all loot tables.
     *
     * @return a copy of the entity-type map; the table values remain mutable editor models
     */
    @NotNull Map<EntityType, LootTable> getAllLootTables();

    /**
     * Gets the identifiers of all configured and runtime loot tables, including variant-specific tables.
     *
     * @return all loot table identifiers
     */
    default @NotNull Collection<String> getLootTableIds() {
        return getAllLootTables().values().stream()
                .map(LootTable::getId)
                .distinct()
                .toList();
    }

    /**
     * Saves all loot tables to their files and publishes the current table models for subsequent loot generation.
     * Call this after completing edits through mutable table or entry models.
     */
    void saveLootTables();

    /**
     * Applies a group of table-model edits, then saves and publishes them for generation. The default
     * implementation runs the callback on the caller's thread and does not serialize concurrent edits;
     * implementations may provide stronger serialization. Callers must coordinate concurrent edits
     * themselves unless the implementation documents that it serializes them.
     *
     * @param edit operation that mutates one or more editor models
     */
    default void editLootTables(@NotNull Runnable edit) {
        edit.run();
        saveLootTables();
    }

    /**
     * Applies a group of editor-model changes, then persists and publishes them. Implementations
     * may execute the edit immediately or schedule it on an executor that owns the shared
     * configuration state. Callers must not assume that this method uses a particular thread.
     * The edit callback must not access player, inventory, world, block, or entity state because
     * some implementations execute it on a global scheduler.
     *
     * @param edit operation that mutates one or more editor models
     * @return a stage completed after persistence and publication finish
     */
    default @NotNull CompletionStage<Void> editLootTablesAsync(@NotNull Runnable edit) {
        try {
            editLootTables(edit);
            return CompletableFuture.completedFuture(null);
        } catch (Throwable throwable) {
            return CompletableFuture.failedFuture(throwable);
        }
    }
}
