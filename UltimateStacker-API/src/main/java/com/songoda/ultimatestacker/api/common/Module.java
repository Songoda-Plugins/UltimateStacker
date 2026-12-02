package com.songoda.ultimatestacker.api.common;

/**
 * Common lifecycle contract for an optional UltimateStacker module.
 */
public interface Module {

    /**
     * Returns whether this module is currently enabled.
     *
     * @return {@code true} if enabled
     */
    boolean isEnabled();
}
