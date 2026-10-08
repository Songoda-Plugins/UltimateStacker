package net.vortexdevelopment.ultimatestacker.api.modules.stack.entity;

import net.vortexdevelopment.ultimatestacker.api.common.Module;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;

public interface StackedEntityManager extends Module {

    /**
     * Checks if the given entity type can be stacked.
     *
     * @param entityType The entity type to check.
     * @return True if the entity type can be stacked, false otherwise.
     */
    boolean canStack(EntityType entityType);

    /**
     * Checks if the given entity can be stacked.
     *
     * @param entity The entity to check.
     * @return True if the entity can be stacked, false otherwise.
     */
    boolean canStack(LivingEntity entity);

    /**
     * Gets the stacked entity for the given entity.
     *
     * @param entity The entity to get the stacked entity for.
     * @return The stacked entity, or null if not stacked.
     */
    @Nullable StackedEntity getStackedEntity(LivingEntity entity);

    /**
     * Creates a new stack for the given entity.
     *
     * @param entity The entity to create a stack for.
     * @param amount The initial amount for the stack.
     * @return The created stacked entity.
     */
    @NotNull StackedEntity createStack(@NotNull LivingEntity entity, @NotNull BigInteger amount);

    /**
     * Merges the source entity stack into the target entity stack.
     *
     * @param targetEntity The target entity to merge into.
     * @param sourceEntity The source entity to merge from.
     * @return True if the merge was successful, false otherwise.
     */
    boolean mergeStack(@NotNull LivingEntity targetEntity, @NotNull LivingEntity sourceEntity);

    /**
     * Removes the stack for the given entity.
     *
     * @param entity The entity to remove the stack for.
     */
    void removeStack(@NotNull LivingEntity entity);

    /**
     * Handles entity spawn and attempts to merge with nearby entities.
     *
     * @param entity The entity that spawned.
     */
    void handleEntitySpawn(@NotNull LivingEntity entity);

    /**
     * Updates the name of the stacked entity based on its amount and other properties.
     *
     * @param stackedEntity The stacked entity to update the name for.
     */
    void updateName(StackedEntity stackedEntity);

    /**
     * Checks if two entities are similar based on active checks (AGE, COLOR, etc).
     *
     * @param e1 First entity.
     * @param e2 Second entity.
     * @return True if they are similar and can stack together.
     */
    boolean areSimilar(@NotNull LivingEntity e1, @NotNull LivingEntity e2);
}
