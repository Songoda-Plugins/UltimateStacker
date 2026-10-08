package net.vortexdevelopment.ultimatestacker.command;

import org.bukkit.ChatColor;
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
        sender.sendMessage(ChatColor.GOLD + "UltimateStacker config options");
        sender.sendMessage(ChatColor.GRAY + "List valid values for the running server version:");
        sender.sendMessage(ChatColor.YELLOW + "/ultimatestacker options stack_instakill"
                + ChatColor.DARK_GRAY + " - "
                + ChatColor.WHITE + "Insta kill cause names (DamageCause + PLAYER_KILL)");
        sender.sendMessage(ChatColor.YELLOW + "/ultimatestacker options stacking_checks"
                + ChatColor.DARK_GRAY + " - "
                + ChatColor.WHITE + "Active stack matching attributes (Modules.Mobs.Active Checks)");
    }

    public static void sendStackInstaKill(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "Insta kill - Modules.Mobs.Insta Kill.Causes");
        sender.sendMessage(ChatColor.GRAY + "Add any Bukkit DamageCause name below. Player-credited kills are not a single cause; use the special tokens.");
        sender.sendMessage("");
        sender.sendMessage(ChatColor.YELLOW + "PLAYER_KILL"
                + ChatColor.WHITE + " - Full stack dies when death counts as a player kill (see Insta Kill.Player Kill If Damaged By Player).");
        sender.sendMessage(ChatColor.YELLOW + "!PLAYER_KILL"
                + ChatColor.WHITE + " - Full stack dies when death does not count as a player kill (non-player kills insta-wipe the stack).");
        sender.sendMessage("");
        sender.sendMessage(ChatColor.GOLD + "Bukkit DamageCause (this API):");
        List<String> names = Arrays.stream(DamageCause.values())
                .map(Enum::name)
                .sorted(Comparator.naturalOrder())
                .collect(Collectors.toList());
        for (String line : wrapCommaList(names)) {
            sender.sendMessage(ChatColor.WHITE + line);
        }
    }

    public static void sendStackingChecks(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "Stacking checks - Modules.Mobs.Active Checks");
        sender.sendMessage(ChatColor.GRAY + "Two mobs only merge if every enabled check matches.");
        sender.sendMessage("");
        sender.sendMessage(ChatColor.YELLOW + "AGE"
                + ChatColor.WHITE + " - Ageable mobs: both baby or both adult.");
        sender.sendMessage(ChatColor.YELLOW + "TAMED"
                + ChatColor.WHITE + " - Tameable: same tamed state; if tamed, same owner.");
        sender.sendMessage(ChatColor.YELLOW + "COLOR"
                + ChatColor.WHITE + " - Colorable mobs: same dye color; wolves: same collar color.");
        sender.sendMessage(ChatColor.YELLOW + "VARIANT"
                + ChatColor.WHITE + " - Parrot, axolotl, frog, mooshroom: same variant.");
        sender.sendMessage(ChatColor.YELLOW + "HAS_EQUIPMENT"
                + ChatColor.WHITE + " - Rough match: both have some armor/held item, or both have none.");
    }

    private static List<String> wrapCommaList(List<String> parts) {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String part : parts) {
            String chunk = (current.length() == 0) ? part : ", " + part;
            if (current.length() + chunk.length() > WRAP_LEN && current.length() > 0) {
                lines.add(current.toString());
                current = new StringBuilder(part);
            } else {
                current.append(chunk);
            }
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }
}
