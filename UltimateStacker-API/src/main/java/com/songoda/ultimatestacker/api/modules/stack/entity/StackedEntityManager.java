package com.songoda.ultimatestacker.api.modules.stack.entity;

import com.songoda.ultimatestacker.api.common.Module;
import com.songoda.ultimatestacker.api.modules.loot.PlayerLootSnapshot;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;
import java.util.Map;

/**
 * Service for creating, querying, and merging stacks of living entities.
 *
 * <p>Methods that inspect or mutate a live entity are synchronous. On Folia, call them from the
 * owning region of every referenced entity. This service does not schedule cross-region calls;
 * entity pairs owned by different regions cannot be synchronously compared or merged.</p>
 */
public interface StackedEntityManager extends Module {

    /**
     * Checks if the given entity type can be stacked.
     *
     * @param entityType entity type to check
     * @return {@code true} if the type is eligible for stacking
     */
    boolean isEntityTypeEnabledForStacking(@NotNull EntityType entityType);

    /**
     * Checks if the given entity can be stacked.
     * Checks isEntityTypeEnabledForStacking and other conditions like age, color, etc.
     *
     * @param entity entity to check
     * @return {@code true} if the entity is eligible for stacking
     */
    boolean canStack(@NotNull LivingEntity entity);

    /**
     * Gets the stacked entity for the given entity.
     *
     * @param entity entity to query
     * @return its stack wrapper, or {@code null} if it is not stacked
     */
    @Nullable StackedEntity getStackedEntity(@NotNull LivingEntity entity);

    /**
     * Calculates the configured custom loot for the entity's current stack amount, using its
     * current killer and recorded damage context when available. Returns an empty map when custom
     * loot is disabled globally or for this entity type.
     *
     * @param entity entity whose stack loot should be calculated
     * @return generated item stacks and their total amounts
     */
    @NotNull Map<ItemStack, BigInteger> calculateLoot(@NotNull LivingEntity entity);

    /**
     * Calculates configured custom loot using an immutable killer-state snapshot.
     * Existing implementations fall back to the legacy calculation.
     *
     * @param entity         entity whose stack loot should be calculated
     * @param killerSnapshot captured killer enchantment state
     * @return generated item stacks and their total amounts
     */
    default @NotNull Map<ItemStack, BigInteger> calculateLoot(@NotNull LivingEntity entity, @NotNull PlayerLootSnapshot killerSnapshot) {
        return calculateLoot(entity);
    }

    /**
     * Creates a new stack for the given entity.
     *
     * @param entity entity to track
     * @param amount initial amount represented by the stack
     * @return the created stack wrapper
     * @throws IllegalArgumentException if the amount is not positive
     */
    @NotNull StackedEntity createStack(@NotNull LivingEntity entity, @NotNull BigInteger amount);

    /**
     * Splits one entity from a stack and spawns it at the given location.
     *
     * @param stackedEntity stack to split
     * @param location      location where the new entity should spawn
     * @return the new entity stack
     * @throws IllegalArgumentException if the stack does not contain an entity to split
     * @throws IllegalStateException    if the current Folia region does not own both the host entity
     *                                  and the destination location
     */
    @NotNull StackedEntity takeAndSpawn(@NotNull StackedEntity stackedEntity, @NotNull Location location);

    /**
     * Splits the requested amount from a stack and spawns it at the given location. If the full
     * stack is taken, the original host entity is removed and the returned stack represents the
     * spawned entities.
     *
     * @param stackedEntity stack to split
     * @param amount        number of entities to split from the stack
     * @param location      location where the new entity should spawn
     * @return the new entity stack
     * @throws IllegalArgumentException if the amount is not positive or exceeds the stack amount
     * @throws IllegalStateException    if the current Folia region does not own both the host entity
     *                                  and the destination location
     */
    @NotNull StackedEntity takeAndSpawn(@NotNull StackedEntity stackedEntity, @NotNull BigInteger amount, @NotNull Location location);

    /**
     * Merges the source entity stack into the target entity stack.
     *
     * @param targetEntity entity that remains after a successful merge
     * @param sourceEntity entity whose amount is merged into the target
     * @return {@code true} if the merge completed; {@code false} if it was ineligible or cancelled by
     * {@link com.songoda.ultimatestacker.api.event.entity.MobStackEvent}
     * @throws IllegalStateException if either entity is not owned by the current Folia region
     */
    boolean mergeStack(@NotNull LivingEntity targetEntity, @NotNull LivingEntity sourceEntity);

    /**
     * Removes the stack for the given entity.
     *
     * @param entity entity whose stack tracking should be removed
     */
    void removeStack(@NotNull LivingEntity entity);

    /**
     * Handles entity spawn and attempts to merge with nearby entities.
     *
     * @param entity newly spawned entity to process
     */
    void handleEntitySpawn(@NotNull LivingEntity entity);

    /**
     * Attempts to absorb a spawning entity into an existing nearby stack before it spawns.
     *
     * @param spawningEntity entity that is currently spawning
     * @return {@code true} if the entity was absorbed into an existing stack and its spawn event
     * should be cancelled; {@code false} if it should spawn normally
     */
    boolean tryPreStackSpawn(@NotNull LivingEntity spawningEntity);

    /**
     * Updates the name of the stacked entity based on its amount and other properties.
     *
     * @param stackedEntity stack whose display name should be refreshed
     */
    void updateName(@NotNull StackedEntity stackedEntity);

    /**
     * Checks if two entities are similar based on active checks (AGE, COLOR, etc).
     *
     * @param e1 first entity
     * @param e2 second entity
     * @return {@code true} if the entities satisfy the configured similarity checks
     * @throws IllegalStateException if either entity is not owned by the current Folia region
     */
    boolean isSimilar(@NotNull LivingEntity e1, @NotNull LivingEntity e2);
}
