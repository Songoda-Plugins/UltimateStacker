package com.songoda.ultimatestacker.command;

import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import org.bukkit.command.CommandSender;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * In-game reference for mob stacking config enums (matches this server's Bukkit API).
 */
public final class StackerConfigOptions {

    private static final int WRAP_LEN = 90;

    private StackerConfigOptions() {
    }

    public static void sendOptionsUsage(CommandSender sender) {
        Lang.send(sender, "Commands.Options Usage Title");
        Lang.send(sender, "Commands.Options Usage Description");
        Lang.send(sender, "Commands.Options Usage Insta Kill");
        Lang.send(sender, "Commands.Options Usage Stacking Checks");
    }

    public static void sendStackInstaKill(CommandSender sender) {
        Lang.send(sender, "Commands.Options Insta Kill Title");
        Lang.send(sender, "Commands.Options Insta Kill Description");
        Lang.send(sender, "Commands.Options Insta Kill Player Token");
        Lang.send(sender, "Commands.Options Insta Kill Negated Player Token");
        Lang.send(sender, "Commands.Options Insta Kill Damage Cause Title");
        List<String> names = Arrays.stream(DamageCause.values())
                .map(Enum::name)
                .sorted(Comparator.naturalOrder())
                .collect(Collectors.toList());
        for (String line : wrapCommaList(names)) {
            Lang.send(sender, "Commands.Options Value List Line", new MiniMessagePlaceholder("values", line));
        }
    }

    public static void sendStackingChecks(CommandSender sender) {
        Lang.send(sender, "Commands.Options Stacking Checks Title");
        Lang.send(sender, "Commands.Options Stacking Checks Description");
        Lang.send(sender, "Commands.Options Stacking Checks Age");
        Lang.send(sender, "Commands.Options Stacking Checks Tamed");
        Lang.send(sender, "Commands.Options Stacking Checks Color");
        Lang.send(sender, "Commands.Options Stacking Checks Variant");
        Lang.send(sender, "Commands.Options Stacking Checks Equipment");
    }

    private static List<String> wrapCommaList(List<String> parts) {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String part : parts) {
            String chunk = (current.isEmpty()) ? part : ", " + part;
            if (current.length() + chunk.length() > WRAP_LEN && !current.isEmpty()) {
                lines.add(current.toString());
                current = new StringBuilder(part);
            } else {
                current.append(chunk);
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines;
    }
}
