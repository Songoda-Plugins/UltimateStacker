package net.vortexdevelopment.ultimatestacker.command;

import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.core.command.CommandSuggester;
import com.songoda.core.command.annotation.*;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import net.vortexdevelopment.ultimatestacker.UltimateStacker;
import net.vortexdevelopment.ultimatestacker.api.UltimateStackerApi;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.entity.StackedEntityManager;
import net.vortexdevelopment.ultimatestacker.config.MobsConfig;
import net.vortexdevelopment.ultimatestacker.stack.StackClearManager;
import net.vortexdevelopment.ultimatestacker.stack.entity.MobLootEditorGui;
import net.vortexdevelopment.ultimatestacker.api.common.Keys;
import net.vortexdevelopment.ultimatestacker.stack.entity.StackedEntityImpl;
import net.vortexdevelopment.ultimatestacker.stack.spawner.SpawnerItemHandler;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;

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
    private net.vortexdevelopment.ultimatestacker.converter.ConverterManager converterManager;

    @BaseCommand
    public void help(@Sender CommandSender sender) {
        Lang.send(sender, "Commands.Help Reload");
        Lang.send(sender, "Commands.Help Loot");
        Lang.send(sender, "Commands.Help Give");
        Lang.send(sender, "Commands.Help Spawn");
        Lang.send(sender, "Commands.Help KillAll");
        Lang.send(sender, "Commands.Help Options");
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
            Lang.send(sender, "Commands.Options Unknown",
                    new MiniMessagePlaceholder("usage", "/ultimatestacker options <stack_instakill|stacking_checks>"));
            StackerConfigOptions.sendOptionsUsage(sender);
        }
    }

    @SubCommand("reload")
    @Permission("ultimatestacker.command.reload")
    public void reload(@Sender CommandSender sender) {
        UltimateStacker.getInstance().runReloadHooks();
        com.songoda.core.text.lang.Lang.send(sender, "General.Reload Success");
    }

    @SubCommand("loot")
    @Permission("ultimatestacker.command.loot")
    public void loot(@Sender Player sender) {
        mobLootEditorGui.openMainMenu((Player) sender);
    }

    @SubCommand("loot {type}")
    @Permission("ultimatestacker.command.loot")
    public void lootType(@Sender CommandSender sender, @Param("type") String type) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return;
        }
        
        try {
            EntityType et = EntityType.valueOf(type.toUpperCase());
            mobLootEditorGui.openLootListMenu((Player) sender, et, 0, 0);
        } catch (Exception e) {
            // Support custom IDs (like sheep_white)
            mobLootEditorGui.openLootListMenu((Player) sender, type, 0, 0);
        }
    }

    @SubCommand("customloots {action}")
    @Permission("ultimatestacker.command.customloots")
    public void customLoots(@Sender CommandSender sender, @Param("action") String action) {
        if (!action.equalsIgnoreCase("enable") && !action.equalsIgnoreCase("disable")) {
            sender.sendMessage("§cUsage: /ultimatestacker customloots <enable|disable>");
            return;
        }

        boolean enable = action.equalsIgnoreCase("enable");
        for (EntityType type : EntityType.values()) {
            if (type.isSpawnable() && type.isAlive()) {
                net.vortexdevelopment.ultimatestacker.config.item.MobSetting setting = mobsConfig.getSettings(type);
                if (setting != null) {
                    setting.setCustomLootEnabled(enable);
                }
            }
        }
        net.vortexdevelopment.vinject.di.ConfigurationContainer.getInstance().saveConfig(MobsConfig.class);
        sender.sendMessage("§aSuccessfully " + (enable ? "enabled" : "disabled") + " custom loot for all entities!");
    }

    @SubCommand("give {player} {type} {amount=1}")
    @Permission("ultimatestacker.command.give")
    public void give(@Sender CommandSender sender, @Param("player") Player target, @Param("type") EntityType type, @Param("amount") int amount) {
        if (!sender.hasPermission("ultimatestacker.command.give")) {
            Lang.send(sender, "General.No Permission");
            return;
        }

        ItemStack item = spawnerItemHandler.createSpawnerItem(type, BigInteger.valueOf(amount));
        target.getInventory().addItem(item);
        
        String formattedName = mobsConfig.getDisplayName(type);
        Lang.send(sender, "Spawners.Given",
            new MiniMessagePlaceholder("amount", String.valueOf(amount)),
            new MiniMessagePlaceholder("type", formattedName),
            new MiniMessagePlaceholder("player", target.getName())
        );
    }

    @SubCommand("spawn {type} {amount=1}")
    @Permission("ultimatestacker.command.spawn")
    public void spawn(@Sender Player sender, @Param("type") EntityType type, @Param("amount") String amountStr) {
        if (!sender.hasPermission("ultimatestacker.command.spawn")) {
            Lang.send(sender, "General.No Permission");
            return;
        }

        if (UltimateStackerApi.getEntityManager() == null) {
            Lang.send(sender, "General.Module Not Enabled", new MiniMessagePlaceholder("module", "Entity Stacking"));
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

        Location loc = sender.getLocation();
        LivingEntity entity = (LivingEntity) loc.getWorld().spawn(loc, type.getEntityClass());
        UltimateStackerApi.getEntityManager().createStack((LivingEntity) entity, amount);

        String formattedName = mobsConfig.getDisplayName(type);
        Lang.send(sender, "Spawners.Spawned",
            new MiniMessagePlaceholder("amount", amount.toString()),
            new MiniMessagePlaceholder("type", formattedName)
        );
    }

    @SubCommand("recipes")
    @Permission("ultimatestacker.command.recipes")
    public void recipes(@Sender CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return;
        }
        spawnerRecipeGui.openMainMenu((Player) sender);
    }

    @SubCommand("killall {killtype}")
    @Permission("ultimatestacker.command.killall")
    public void killAll(@Sender CommandSender sender, @Param("killtype") String type) {
        if (type.equalsIgnoreCase("items")) {
            int count = stackClearManager.killItems(sender);
            Lang.send(sender, "General.KillAll Items", new MiniMessagePlaceholder("amount", String.valueOf(count)));
        } else if (type.equalsIgnoreCase("entities") || type.equalsIgnoreCase("mobs")) {
            int count = stackClearManager.killEntities(sender);
            Lang.send(sender, "General.KillAll Entities", new MiniMessagePlaceholder("amount", String.valueOf(count)));
        } else {
            sender.sendMessage("§cInvalid type! Use 'items' or 'entities'.");
        }
    }

    @SubCommand("convert {plugin}")
    @Permission("ultimatestacker.command.convert")
    public void convert(@Sender CommandSender sender, @Param("plugin") String plugin) {
        if (!sender.hasPermission("ultimatestacker.command.convert")) {
            Lang.send(sender, "General.No Permission");
            return;
        }

        net.vortexdevelopment.ultimatestacker.converter.StackerConverter converter = converterManager.getConverter(plugin);
        if (converter == null) {
            sender.sendMessage("§cUnknown or unavailable converter: " + plugin);
            sender.sendMessage("§cAvailable converters: " + String.join(", ", converterManager.getAvailableConverters().stream().map(net.vortexdevelopment.ultimatestacker.converter.StackerConverter::getName).toArray(String[]::new)));
            return;
        }

        converter.convert(sender);
    }

    @TabComplete(param = "killtype")
    public List<String> tabCompleteKillAll(@Current String partial) {
        return filterCompletions(partial, "items", "entities");
    }

    @TabComplete(param = "action")
    public List<String> tabCompleteAction(@Current String partial) {
        return filterCompletions(partial, "enable", "disable");
    }

    @TabComplete(param = "type")
    public List<String> tabCompleteEntityTypes(@Current String partial) {
        // Suggest only living, spawnable entity types
        return filterCompletions(partial, Arrays.stream(EntityType.values())
                .filter(EntityType::isSpawnable)
                .filter(EntityType::isAlive)
                .map(e -> e.name().toLowerCase())
                .toArray(String[]::new));
    }

    @TabComplete(param = "amount")
    public List<String> tabCompleteAmount(@Current String partial) {
        return filterCompletions(partial, "1", "10", "64", "100", "1000");
    }

    @TabComplete(param = "player")
    public List<String> tabCompletePlayers(@Current String partial) {
        return filterOnlinePlayers(partial);
    }

    @TabComplete(param = "plugin")
    public List<String> tabCompleteConvertPlugins(@Current String partial) {
        return filterCompletions(partial, converterManager.getAvailableConverters().stream().map(c -> c.getName()).toArray(String[]::new));
    }

    @TabComplete(param = "option")
    public List<String> tabCompleteOptions(@Current String partial) {
        return filterCompletions(partial, "stack_instakill", "stacking_checks");
    }
    @Inject
    private net.vortexdevelopment.ultimatestacker.stack.spawner.SpawnerRecipeGui spawnerRecipeGui;
}
