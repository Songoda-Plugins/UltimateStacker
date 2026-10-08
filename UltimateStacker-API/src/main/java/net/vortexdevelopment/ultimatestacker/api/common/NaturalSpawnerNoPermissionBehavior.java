package net.vortexdevelopment.ultimatestacker.api.common;

/**
 * When breaking a natural (untracked) spawner with {@code Require Permission} enabled
 * and the player lacks {@code ultimatestacker.break.natural}.
 */
public enum NaturalSpawnerNoPermissionBehavior {

    /**
     * Cancel the break and notify the player (spawner block stays).
     */
    CANCEL_AND_MESSAGE,

    /**
     * Do not handle the event; vanilla break proceeds (typically no custom spawner item).
     */
    ALLOW_VANILLA_BREAK
}
