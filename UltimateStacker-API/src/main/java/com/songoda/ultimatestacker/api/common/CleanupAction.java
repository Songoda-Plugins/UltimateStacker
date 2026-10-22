package com.songoda.ultimatestacker.api.common;

/**
 * Defines how invalid persisted records are handled while loading runtime caches.
 */
public enum CleanupAction {
    /**
     * Skip adding the invalid entry to the runtime cache.
     */
    SKIP,

    /**
     * Skip adding to cache and log a warning in the console.
     */
    WARN,

    /**
     * Delete the invalid entry from the database and log the details.
     */
    REMOVE
}
