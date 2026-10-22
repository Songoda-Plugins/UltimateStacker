package com.songoda.ultimatestacker.api.modules.loot;

import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;
import java.util.Objects;

/**
 * Inputs used to generate loot for an entity or entity type.
 * <p>
 * Use {@link #forEntity(Entity)} when evaluating a live entity, or
 * {@link #forEntityType(EntityType)} to generate type-based loot without one.
 * Entity-based contexts must be created and evaluated on the entity's owning region on Folia.
 */
public final class LootContext {

    private final @Nullable Entity entity;
    private final @NotNull EntityType entityType;
    private final @NotNull BigInteger stackAmount;
    private final boolean playerKilled;
    private final boolean playerDamaged;
    private final @Nullable String deathCause;
    private final @NotNull PlayerLootSnapshot killerSnapshot;
    private final @Nullable Integer vanillaExperience;

    private LootContext(Builder builder) {
        if (builder.entity == null && builder.entityType == null) {
            throw new IllegalStateException("A loot context requires an entity or entity type");
        }

        this.entity = builder.entity;
        this.entityType = builder.entityType == null ? builder.entity.getType() : builder.entityType;
        this.stackAmount = Objects.requireNonNull(builder.stackAmount, "stackAmount");
        this.playerKilled = builder.playerKilled;
        this.playerDamaged = builder.playerDamaged;
        this.deathCause = builder.deathCause;
        this.killerSnapshot = Objects.requireNonNull(builder.killerSnapshot, "killerSnapshot");
        this.vanillaExperience = builder.vanillaExperience;
    }

    /**
     * Creates a context for a live entity. Its type is taken from {@link Entity#getType()}.
     * The represented stack amount defaults to one.
     *
     * @param entity entity used for loot conditions, variants, and equipment drops
     * @return a context builder
     */
    public static @NotNull Builder forEntity(@NotNull Entity entity) {
        return new Builder(Objects.requireNonNull(entity, "entity"), null);
    }

    /**
     * Creates a context for static loot generation without a live entity.
     * Entity-specific conditions and equipment drops cannot be evaluated.
     * The represented stack amount defaults to one.
     *
     * @param entityType type whose loot table is used
     * @return a context builder
     */
    public static @NotNull Builder forEntityType(@NotNull EntityType entityType) {
        return new Builder(null, Objects.requireNonNull(entityType, "entityType"));
    }

    public @Nullable Entity entity() {
        return entity;
    }

    public @NotNull EntityType entityType() {
        return entityType;
    }

    public @NotNull BigInteger stackAmount() {
        return stackAmount;
    }

    public boolean playerKilled() {
        return playerKilled;
    }

    public boolean playerDamaged() {
        return playerDamaged;
    }

    public @Nullable String deathCause() {
        return deathCause;
    }

    public @NotNull PlayerLootSnapshot killerSnapshot() {
        return killerSnapshot;
    }

    /**
     * Returns the vanilla experience amount captured from the death event, if supplied.
     * It is used only when the configured loot table has no experience override.
     *
     * @return vanilla experience amount, or {@code null} when not supplied
     */
    public @Nullable Integer vanillaExperience() {
        return vanillaExperience;
    }

    public static final class Builder {

        private final @Nullable Entity entity;
        private final @Nullable EntityType entityType;
        private BigInteger stackAmount = BigInteger.ONE;
        private boolean playerKilled;
        private boolean playerDamaged;
        private @Nullable String deathCause;
        private PlayerLootSnapshot killerSnapshot = PlayerLootSnapshot.EMPTY;
        private @Nullable Integer vanillaExperience;

        private Builder(@Nullable Entity entity, @Nullable EntityType entityType) {
            this.entity = entity;
            this.entityType = entityType;
        }

        public @NotNull Builder stackAmount(@NotNull BigInteger stackAmount) {
            this.stackAmount = Objects.requireNonNull(stackAmount, "stackAmount");
            return this;
        }

        public @NotNull Builder playerKilled(boolean playerKilled) {
            this.playerKilled = playerKilled;
            return this;
        }

        public @NotNull Builder playerDamaged(boolean playerDamaged) {
            this.playerDamaged = playerDamaged;
            return this;
        }

        /**
         * Sets the special source entity identifier used by conditions such as {@code KILLED_BY_FROG}.
         * When omitted for a live entity, UltimateStacker reads its recorded source identifier.
         *
         * @param deathCause source entity identifier, or {@code null} to infer it from the entity
         * @return this builder
         */
        public @NotNull Builder deathCause(@Nullable String deathCause) {
            this.deathCause = deathCause;
            return this;
        }

        public @NotNull Builder killerSnapshot(@NotNull PlayerLootSnapshot killerSnapshot) {
            this.killerSnapshot = Objects.requireNonNull(killerSnapshot, "killerSnapshot");
            return this;
        }

        /**
         * Sets the vanilla amount from the death event for use when no table override exists.
         * A type-only or non-death context may omit this value; its vanilla experience fallback will be zero.
         *
         * @param vanillaExperience vanilla experience amount reported by the death event
         * @return this builder
         */
        public @NotNull Builder vanillaExperience(int vanillaExperience) {
            this.vanillaExperience = vanillaExperience;
            return this;
        }

        public @NotNull LootContext build() {
            return new LootContext(this);
        }
    }
}
