package com.songoda.ultimatestacker.api.common;

import com.songoda.core.SongodaPlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;

/**
 * Public persistent data keys used by UltimateStacker.
 *
 * <p>Use these constants with Bukkit's {@code PersistentDataContainer} to read or write
 * UltimateStacker's data. Each key is namespaced to UltimateStacker. The documented data type
 * is the type currently written by the plugin; {@link #SPAWNER_AMOUNT} readers also accept the
 * older integer representation.</p>
 */
public final class Keys {

    /**
     * Spawner item amount, stored as a decimal {@link String} so it can represent a
     * {@link BigInteger}. Readers also accept the legacy {@link Integer} format.
     */
    @NotNull
    public static final NamespacedKey SPAWNER_AMOUNT = key("spawner_amount");

    /**
     * Spawner item entity type, stored as the {@link EntityType#name()}
     * {@link String}.
     */
    @NotNull
    public static final NamespacedKey SPAWNER_TYPE = key("spawner_type");

    /**
     * Entity marker indicating the mob was spawned by a spawner. Stored as a {@link Byte}
     * marker with value {@code 1}.
     */
    @NotNull
    public static final NamespacedKey SPAWNER_MOB = key("spawner_spawned_mob");

    /**
     * Amount represented by a stacked mob or dropped item, stored as a decimal {@link String}
     * to support arbitrary precision counts.
     */
    @NotNull
    public static final NamespacedKey STACK_AMOUNT = key("stack_amount");

    /**
     * Initial amount assigned to a newly spawned mob stack. Stored as a decimal {@link String}
     * and consumed by the spawn listener when it creates the stack.
     */
    @NotNull
    public static final NamespacedKey INITIAL_STACK = key("initial_stack_amount");

    /**
     * Custom loot table identifier assigned to an entity, stored as a {@link String}.
     */
    @NotNull
    public static final NamespacedKey CUSTOM_LOOT_TABLE = key("loot_table");

    /**
     * Entity marker recording that its custom name was set by a player. Stored as a
     * {@link Byte} marker with value {@code 1}.
     */
    @NotNull
    public static final NamespacedKey CUSTOM_NAMED = key("custom_named");

    /**
     * UUID of the last player credited with damaging an entity, stored as a {@link String}.
     */
    @NotNull
    public static final NamespacedKey LAST_PLAYER_DAMAGER = key("last_player_damager");

    /**
     * UUID of the player responsible for the most recent entity-caused damage, stored as a String.
     */
    @NotNull
    public static final NamespacedKey LAST_PLAYER_KILLER = key("last_player_killer");

    /**
     * Looting level captured when the last player damage was dealt, stored as an {@link Integer}.
     */
    @NotNull
    public static final NamespacedKey LAST_PLAYER_LOOTING = key("last_player_looting");

    /**
     * Fire Aspect level captured when the last player damage was dealt, stored as an {@link Integer}.
     */
    @NotNull
    public static final NamespacedKey LAST_PLAYER_FIRE_ASPECT = key("last_player_fire_aspect");

    /**
     * Knockback level captured when the last player damage was dealt, stored as an {@link Integer}.
     */
    @NotNull
    public static final NamespacedKey LAST_PLAYER_KNOCKBACK = key("last_player_knockback");

    /**
     * Entity type credited with the last damage, stored as a {@link String}. Values are entity
     * type names, with special values such as {@code CHARGED_CREEPER} and {@code FROG_*}.
     */
    @NotNull
    public static final NamespacedKey LAST_DAMAGE_CAUSE_ENTITY = key("last_damage_cause_entity");
    /**
     * Bukkit creature spawn reason, stored as the {@link String} returned by
     * {@code CreatureSpawnEvent.SpawnReason.name()}.
     */
    @NotNull
    public static final NamespacedKey SPAWN_REASON = key("spawn_reason");

    /**
     * Temporary identifier used to mark entities already visited during one stacking pass.
     * Stored as a {@link String} and removed after the pass.
     */
    @NotNull
    public static final NamespacedKey STACK_SESSION = key("stack_session");

    /**
     * World full time in ticks before a newly split mob may merge into another stack. Stored as
     * a {@link Long}.
     */
    @NotNull
    public static final NamespacedKey BREED_NO_MERGE_UNTIL = key("breed_no_merge_until");

    /**
     * Marks a mob created when a stack is split during breeding. Stored as a {@link Byte}
     * marker with value {@code 1}.
     */
    @NotNull
    public static final NamespacedKey BREED_SPLIT_PRODUCT = key("breed_split_product");

    /**
     * Marks an entity stack originating from baby mobs that is being monitored for aging.
     * Stored as a {@link Byte} marker with value {@code 1}.
     */
    @NotNull
    public static final NamespacedKey STACK_BABY_MARKER = key("stack_baby_marker");

    /**
     * Last recorded age of a baby mob stack, stored as an {@link Integer} tick count.
     */
    @NotNull
    public static final NamespacedKey LAST_STACKED_BABY_AGE = key("last_stacked_baby_age");

    /**
     * Total experience represented by a stacked experience orb, stored as an {@link Integer}.
     */
    @NotNull
    public static final NamespacedKey EXPERIENCE_VALUE = key("stack_value");

    private Keys() {
    }

    private static @NotNull NamespacedKey key(@NotNull String key) {
        return new NamespacedKey(SongodaPlugin.getInstance(), key);
    }
}
