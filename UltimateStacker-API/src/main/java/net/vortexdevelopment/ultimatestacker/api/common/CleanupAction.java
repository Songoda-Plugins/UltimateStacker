package net.vortexdevelopment.ultimatestacker.api.common;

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
