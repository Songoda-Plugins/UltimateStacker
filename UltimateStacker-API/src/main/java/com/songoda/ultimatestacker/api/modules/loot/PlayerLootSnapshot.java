package com.songoda.ultimatestacker.api.modules.loot;

/**
 * Immutable player combat state used while generating entity loot.
 * The canonical constructor rejects negative enchantment levels.
 *
 * @param lootingLevel    main-hand Looting enchantment level when captured; must be non-negative
 * @param fireAspectLevel main-hand Fire Aspect enchantment level when captured; must be non-negative
 * @param knockbackLevel  main-hand Knockback enchantment level when captured; must be non-negative
 */
public record PlayerLootSnapshot(int lootingLevel, int fireAspectLevel, int knockbackLevel) {

    /**
     * Snapshot used when no player combat state is available.
     */
    public static final PlayerLootSnapshot EMPTY = new PlayerLootSnapshot(0, 0, 0);

    public PlayerLootSnapshot {
        if (lootingLevel < 0 || fireAspectLevel < 0 || knockbackLevel < 0) {
            throw new IllegalArgumentException("Enchantment levels cannot be negative");
        }
    }
}
