package net.vortexdevelopment.ultimatestacker.api.modules.loot;

import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.math.BigInteger;
import java.util.List;
import java.util.Map;

public interface LootManager {

    Object getLootTable(EntityType entityType);

    /**
     * Gets the loot table for the given entity, accounting for variants (like sheep color).
     *
     * @param entity The entity.
     * @return The loot table, or a new one if it doesn't exist.
     */
    Object getLootTable(Entity entity);

    /**
     * Gets the loot table for the given ID.
     *
     * @param id The ID of the loot table.
     * @return The loot table, or a new one if it doesn't exist.
     */
    Object getLootTable(String id);

    /**
     * Sets the loot table for the given entity type.
     *
     * @param entityType The entity type to set the loot table for.
     * @param lootTable The loot table to set.
     */
    void setLootTable(EntityType entityType, Object lootTable);

    /**
     * Adds a loot entry to the loot table for the given entity type.
     *
     * @param entityType The entity type to add the entry for.
     * @param entry The loot entry to add.
     */
    void addLootEntry(EntityType entityType, Object entry);

    /**
     * Adds a loot entry to the loot table with the given ID.
     *
     * @param tableId The ID of the loot table.
     * @param entry The loot entry to add.
     */
    void addLootEntry(String tableId, Object entry);

    /**
     * Removes a loot entry from the loot table for the given entity type.
     *
     * @param entityType The entity type to remove the entry for.
     * @param entry The loot entry to remove.
     */
    void removeLootEntry(EntityType entityType, Object entry);

    /**
     * Removes a loot entry from the loot table with the given ID.
     *
     * @param tableId The ID of the loot table.
     * @param entry The loot entry to remove.
     */
    void removeLootEntry(String tableId, Object entry);

    /**
     * Generates loot for the given entity based on its stack amount.
     *
     * @param entity The entity to generate loot for.
     * @param entityType The entity type.
     * @param stackAmount The stack amount.
     * @param killer The player who killed the entity, or null.
     * @param playerKilled Whether a player killed the entity.
     * @param playerDamaged Whether a player damaged the entity.
     * @return A list of item stacks to drop.
     */
    Map<org.bukkit.inventory.ItemStack, java.math.BigInteger> generateLoot(Entity entity, EntityType entityType, java.math.BigInteger stackAmount,
                                 Player killer, boolean playerKilled, boolean playerDamaged, String deathCause);

    /**
     * Calculates the experience to drop for the given entity based on its stack amount and vanilla default.
     *
     * @param entity The entity.
     * @param entityType The entity type.
     * @param stackAmount The stack amount.
     * @param killer The player who killed the entity, or null.
     * @param vanillaExp The vanilla exp amount that would be dropped for a single entity.
     * @return The total amount of experience to drop.
     */
    java.math.BigInteger generateExp(Entity entity, EntityType entityType, java.math.BigInteger stackAmount, Player killer, int vanillaExp);



    /**
     * Gets all loot tables.
     *
     * @return A map of entity types to their loot tables.
     */
    Map<EntityType, Object> getAllLootTables();

    /**
     * Saves all loot tables to their files.
     */
    void saveLootTables();
}
