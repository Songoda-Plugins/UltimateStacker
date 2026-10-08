package net.vortexdevelopment.ultimatestacker.api.common;

import org.bukkit.NamespacedKey;
import com.songoda.core.SongodaPlugin;

/**
 * Common NamespacedKeys used by UltimateStacker.
 */
public class Keys {

    // Spawner Keys
    public static final NamespacedKey SPAWNER_AMOUNT = key("spawner_amount");
    public static final NamespacedKey SPAWNER_TYPE = key("spawner_type");
    public static final NamespacedKey SPAWNER_MOB = key("spawner_spawned_mob");

    // Entity Keys
    public static final NamespacedKey STACK_AMOUNT = key("stack_amount");
    public static final NamespacedKey INITIAL_STACK = key("initial_stack_amount");
    public static final NamespacedKey CUSTOM_LOOT_TABLE = key("loot_table");
    public static final NamespacedKey CUSTOM_NAMED = key("custom_named");

    // Damage/Kill Keys
    public static final NamespacedKey LAST_PLAYER_DAMAGER = key("last_player_damager");
    public static final NamespacedKey LAST_DAMAGE_CAUSE_ENTITY = key("last_damage_cause_entity");
    public static final NamespacedKey SPAWN_REASON = key("spawn_reason");
    public static final NamespacedKey STACK_SESSION = key("stack_session");

    /**
     * World full time (ticks) until this mob may merge into stacks again after a breed-split spawn.
     */
    public static final NamespacedKey BREED_NO_MERGE_UNTIL = key("breed_no_merge_until");

    /** Set on mobs spawned from stacked breed-split (used when tracking merge-back cooldowns). */
    public static final NamespacedKey BREED_SPLIT_PRODUCT = key("breed_split_product");

    /**
     * When set, this stack was formed only from baby mobs (used to detect improper mass aging).
     */
    public static final NamespacedKey STACK_BABY_MARKER = key("stack_baby_marker");

    /** Last known baby age (negative) for stacked babies, updated while the stack is still babies. */
    public static final NamespacedKey LAST_STACKED_BABY_AGE = key("last_stacked_baby_age");

    private static NamespacedKey key(String key) {
        return new NamespacedKey(SongodaPlugin.getInstance(), key);
    }
}
