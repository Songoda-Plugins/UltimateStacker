package com.songoda.ultimatestacker.loot.gui;

import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Tracks the currently active loot editor view or chat prompt for each player.
 */
public final class LootEditorSession {
    private static final AtomicLong NEXT_ID = new AtomicLong();
    private static final ConcurrentHashMap<UUID, Long> ACTIVE_SESSIONS = new ConcurrentHashMap<>();

    private LootEditorSession() {
    }

    public static long begin(Player player) {
        long sessionId = NEXT_ID.incrementAndGet();
        ACTIVE_SESSIONS.put(player.getUniqueId(), sessionId);
        return sessionId;
    }

    public static boolean isCurrent(Player player, long sessionId) {
        return ACTIVE_SESSIONS.getOrDefault(player.getUniqueId(), -1L) == sessionId;
    }

    public static Long current(Player player) {
        return ACTIVE_SESSIONS.get(player.getUniqueId());
    }

    public static void invalidate(Player player, long sessionId) {
        ACTIVE_SESSIONS.remove(player.getUniqueId(), sessionId);
    }

    public static void invalidate(Player player) {
        ACTIVE_SESSIONS.remove(player.getUniqueId());
    }
}
