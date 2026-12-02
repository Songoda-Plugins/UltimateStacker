package com.songoda.ultimatestacker.loot.gui;

import com.songoda.core.spi.ChatPrompts;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

public final class LootEditorInput {
    private LootEditorInput() {
    }

    public static void awaitInput(Player player, Consumer<String> callback) {
        long sessionId = LootEditorSession.begin(player);
        ChatPrompts.promptPlayer(player, input -> {
            if (input != null && LootEditorSession.isCurrent(player, sessionId)) {
                callback.accept(input.trim());
            }
        });
    }
}
