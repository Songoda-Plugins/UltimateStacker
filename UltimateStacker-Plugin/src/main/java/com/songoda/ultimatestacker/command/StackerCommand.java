package com.songoda.ultimatestacker.command;

import com.songoda.core.command.CommandSuggester;
import com.songoda.core.command.annotation.BaseCommand;
import com.songoda.core.command.annotation.Command;
import com.songoda.core.command.annotation.Current;
import com.songoda.core.command.annotation.Param;
import com.songoda.core.command.annotation.Permission;
import com.songoda.core.command.annotation.Sender;
import com.songoda.core.command.annotation.SubCommand;
import com.songoda.core.command.annotation.TabComplete;
import com.songoda.core.compatibility.ServerProject;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntityManager;
import com.songoda.ultimatestacker.config.LootTablesConfig;
import com.songoda.ultimatestacker.config.MobsConfig;
import com.songoda.ultimatestacker.config.item.MobSetting;
import com.songoda.ultimatestacker.converter.ConverterManager;
import com.songoda.ultimatestacker.converter.StackerConverter;
import com.songoda.ultimatestacker.stack.StackClearManager;
import com.songoda.ultimatestacker.loot.gui.MobLootEditorGui;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerItemHandler;
import com.songoda.ultimatestacker.stack.spawner.gui.SpawnerRecipeGui;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

@Command(value = "ultimatestacker", aliases = {"us", "stacker"})
public class StackerCommand implements CommandSuggester {

    @Inject
    private MobLootEditorGui mobLootEditorGui;

    @Inject
    private MobsConfig mobsConfig;

    @Inject
    private SpawnerItemHandler spawnerItemHandler;

    @Inject
    private StackClearManager stackClearManager;

    @Inject
    private SpawnerRecipeGui spawnerRecipeGui;

    @Inject
    private StackedEntityManager stackedEntityManager;

    @Inject
    private LootManager lootManager;

    @Inject
    private ConverterManager converterManager;

    @BaseCommand
    public void help(@Sender CommandSender sender) {
        Lang.send(sender, "Commands.Help Reload");
        Lang.send(sender, "Commands.Help Loot");
        Lang.send(sender, "Commands.Help Give");
        Lang.send(sender, "Commands.Help Spawn");
        Lang.send(sender, "Commands.Help Recipes");
        Lang.send(sender, "Commands.Help Custom Loots");
        Lang.send(sender, "Commands.Help KillAll");
        Lang.send(sender, "Commands.Help Options");
        Lang.send(sender, "Commands.Help Convert");
    }

    @SubCommand("options")
    @Permission("ultimatestacker.command.options")
    public void optionsMenu(@Sender CommandSender sender) {
        StackerConfigOptions.sendOptionsUsage(sender);
    }

    @SubCommand("options {option}")
    @Permission("ultimatestacker.command.options")
    public void options(@Sender CommandSender sender, @Param("option") String option) {
        String key = option.toLowerCase().replace('-', '_');
        if (key.equals("stack_instakill")) {
            StackerConfigOptions.sendStackInstaKill(sender);
        } else if (key.equals("stacking_checks")) {
            StackerConfigOptions.sendStackingChecks(sender);
        } else {
            Lang.send(sender, "Commands.Options Unknown");
            StackerConfigOptions.sendOptionsUsage(sender);
        }
    }

    @SubCommand("reload")
    @Permission("ultimatestacker.command.reload")
    public void reload(@Sender CommandSender sender) {
        runOnGlobalThread(() -> {
            synchronized (LootTablesConfig.MUTATION_LOCK) {
                UltimateStacker.getInstance().runReloadHooks();
            }
            Runnable sendSuccess = () -> Lang.send(sender, "General.Reload Success");
            if (sender instanceof Player player) {
                runOnEntityThread(player, sendSuccess);
            } else {
                sendSuccess.run();
            }
        });
    }

    @SubCommand("loot")
    @Permission("ultimatestacker.command.loot")
    public void loot(@Sender Player sender) {
        runOnEntityThread(sender, () -> mobLootEditorGui.openMainMenu(sender));
    }

    @SubCommand("loot {type}")
    @Permission("ultimatestacker.command.loot")
    public void lootType(@Sender CommandSender sender, @Param("type") String type) {
        if (!(sender instanceof Player)) {
            Lang.send(sender, "General.Player Only Command");
            return;
        }

        try {
            EntityType et = EntityType.valueOf(type.toUpperCase());
            Player player = (Player) sender;
            runOnEntityThread(player, () -> mobLootEditorGui.openLootListMenu(player, et, 0, 0));
        } catch (IllegalArgumentException e) {
            // Support custom IDs (like sheep_white)
            Player player = (Player) sender;
            runOnEntityThread(player, () -> mobLootEditorGui.openLootListMenu(player, type, 0, 0));
        }
    }

    @SubCommand("customloots {action}")
    @Permission("ultimatestacker.command.customloots")
    public void customLoots(@Sender CommandSender sender, @Param("action") String action) {
        if (!action.equalsIgnoreCase("enable") && !action.equalsIgnoreCase("disable")) {
            Lang.send(sender, "Commands.Custom Loot Usage");
            return;
        }

        boolean enable = action.equalsIgnoreCase("enable");
        runOnGlobalThread(() -> {
            for (EntityType type : EntityType.values()) {
                if (type.isSpawnable() && type.isAlive()) {
                    MobSetting setting = mobsConfig.getSettings(type);
                    if (setting != null) {
                        setting.setCustomLootEnabled(enable);
                    }
                }
            }
            ConfigurationContainer.getInstance().saveConfig(MobsConfig.class);
            Runnable sendResult = () -> Lang.send(sender, enable ? "Commands.Custom Loot Enabled" : "Commands.Custom Loot Disabled");
            if (sender instanceof Player player) {
                runOnEntityThread(player, sendResult);
            } else {
                sendResult.run();
            }
        });
    }

    @SubCommand("give {player} {type} {amount=1}")
    @Permission("ultimatestacker.command.give")
    public void give(@Sender CommandSender sender, @Param("player") Player target, @Param("type") EntityType type, @Param("amount") int amount) {
        if (amount < 1) {
            Lang.send(sender, "General.Amount Min");
            return;
        }

        ItemStack item = spawnerItemHandler.createSpawnerItem(type, BigInteger.valueOf(amount));
        String formattedName = mobsConfig.getDisplayName(type);
        runOnEntityThread(target, () -> {
            Map<Integer, ItemStack> overflow = target.getInventory().addItem(item);
            overflow.values().forEach(overflowItem -> target.getWorld().dropItemNaturally(target.getLocation(), overflowItem));
            sendGiveResult(sender, amount, formattedName, target.getName());
        });
    }

    private void sendGiveResult(CommandSender sender, int amount, String formattedName, String targetName) {
        Runnable send = () -> Lang.send(sender, "Spawners.Given",
                new MiniMessagePlaceholder("amount", String.valueOf(amount)),
                new MiniMessagePlaceholder("type", formattedName),
                new MiniMessagePlaceholder("player", targetName));
        if (sender instanceof Player player) {
            runOnEntityThread(player, send);
        } else {
            runOnGlobalThread(send);
        }
    }

    @SubCommand("spawn {type} {amount=1}")
    @Permission("ultimatestacker.command.spawn")
    public void spawn(@Sender Player sender, @Param("type") EntityType type, @Param("amount") String amountStr) {
        if (stackedEntityManager == null || !stackedEntityManager.isEnabled()) {
            Lang.send(sender, "General.Module Not Enabled");
            return;
        }

        if (!type.isAlive()) {
            Lang.send(sender, "General.Only Living");
            return;
        }

        BigInteger amount;
        try {
            amount = new BigInteger(amountStr);
        } catch (NumberFormatException e) {
            Lang.send(sender, "General.Invalid Amount", new MiniMessagePlaceholder("amount", amountStr));
            return;
        }

        if (amount.compareTo(BigInteger.ONE) < 0) {
            Lang.send(sender, "General.Amount Min");
            return;
        }

        runOnEntityThread(sender, () -> {
            Location loc = sender.getLocation();
            LivingEntity entity = (LivingEntity) loc.getWorld().spawn(loc, type.getEntityClass());
            stackedEntityManager.createStack(entity, amount);

            String formattedName = mobsConfig.getDisplayName(type);
            Lang.send(sender, "Spawners.Spawned",
                    new MiniMessagePlaceholder("amount", amount.toString()),
                    new MiniMessagePlaceholder("type", formattedName)
            );
        });
    }

    @SubCommand("recipes")
    @Permission("ultimatestacker.command.recipes")
    public void recipes(@Sender CommandSender sender) {
        if (!(sender instanceof Player)) {
            Lang.send(sender, "General.Player Only Command");
            return;
        }
        Player player = (Player) sender;
        runOnEntityThread(player, () -> spawnerRecipeGui.openMainMenu(player));
    }

    @SubCommand("killall {killtype}")
    @Permission("ultimatestacker.command.killall")
    public void killAll(@Sender CommandSender sender, @Param("killtype") String type) {
        if (type.equalsIgnoreCase("items")) {
            stackClearManager.killItems(count -> sendKillAllResult(sender, true, count));
        } else if (type.equalsIgnoreCase("entities") || type.equalsIgnoreCase("mobs")) {
            stackClearManager.killEntities(count -> sendKillAllResult(sender, false, count));
        } else {
            Lang.send(sender, "Commands.KillAll Invalid Type");
        }
    }

    @SubCommand("convert {plugin}")
    @Permission("ultimatestacker.command.convert")
    public void convert(@Sender CommandSender sender, @Param("plugin") String plugin) {
        converterManager.convert(plugin, sender);
    }

    private void sendKillAllResult(CommandSender sender, boolean items, int count) {
        Runnable send = () -> Lang.send(sender, items ? "General.KillAll Items" : "General.KillAll Entities",
                new MiniMessagePlaceholder("amount", String.valueOf(count))
        );
        if (sender instanceof Player player) {
            runOnEntityThread(player, send);
        } else {
            runOnGlobalThread(send);
        }
    }

    private void runOnEntityThread(Player player, Runnable task) {
        if (ServerProject.isFolia()) {
            SchedulerUtils.runEntityTask(UltimateStacker.getInstance(), player, task);
        } else {
            task.run();
        }
    }

    private void runOnGlobalThread(Runnable task) {
        if (ServerProject.isFolia()) {
            SchedulerUtils.runTask(UltimateStacker.getInstance(), task);
        } else {
            task.run();
        }
    }

    @TabComplete(param = "killtype")
    public List<String> tabCompleteKillAll(@Current String partial) {
        return filterCompletions(partial, "items", "entities", "mobs");
    }

    @TabComplete(param = "action")
    public List<String> tabCompleteAction(@Current String partial) {
        return filterCompletions(partial, "enable", "disable");
    }

    @TabComplete(param = "type")
    public List<String> tabCompleteEntityTypes(@Current String partial) {
        return filterCompletions(partial, Arrays.stream(EntityType.values())
                .filter(EntityType::isSpawnable)
                .filter(EntityType::isAlive)
                .map(e -> e.name().toLowerCase(Locale.ROOT))
                .toArray(String[]::new));
    }

    @TabComplete(command = "loot {type}")
    public List<String> tabCompleteLootTypes(@Current String partial) {
        Map<String, String> suggestions = new TreeMap<>();
        for (EntityType entityType : EntityType.values()) {
            if (entityType.isSpawnable() && entityType.isAlive()) {
                String name = entityType.name().toLowerCase(Locale.ROOT);
                suggestions.putIfAbsent(normalizeLootId(name), name);
            }
        }
        for (String lootTableId : lootManager.getLootTableIds()) {
            if (!lootTableId.isBlank()) {
                suggestions.putIfAbsent(normalizeLootId(lootTableId), lootTableId);
            }
        }
        return filterCompletions(partial, suggestions.values().toArray(String[]::new));
    }

    private String normalizeLootId(String lootTableId) {
        return lootTableId.toLowerCase(Locale.ROOT).replace("minecraft:", "").replace('_', '/');
    }

    @TabComplete(param = "amount")
    public List<String> tabCompleteAmount(@Current String partial) {
        return filterCompletions(partial, "1", "10", "64", "100", "1000");
    }

    @TabComplete(param = "player")
    public List<String> tabCompletePlayers(@Current String partial) {
        return filterOnlinePlayers(partial);
    }

    @TabComplete(param = "option")
    public List<String> tabCompleteOptions(@Current String partial) {
        return filterCompletions(partial, "stack_instakill", "stacking_checks");
    }

    @TabComplete(param = "plugin")
    public List<String> tabCompleteConvertPlugins(@Current String partial) {
        return filterCompletions(partial, Stream.concat(
                        Stream.of("UltimateStacker"),
                        converterManager.getAvailableConverters().stream().map(StackerConverter::getName))
                .toArray(String[]::new));
    }
}
