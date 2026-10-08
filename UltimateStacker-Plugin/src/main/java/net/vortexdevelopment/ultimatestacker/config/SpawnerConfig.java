package net.vortexdevelopment.ultimatestacker.config;

import lombok.Getter;
import net.vortexdevelopment.ultimatestacker.api.common.CleanupAction;
import net.vortexdevelopment.ultimatestacker.api.common.NaturalSpawnerNoPermissionBehavior;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import net.vortexdevelopment.ultimatestacker.PlatformSupport;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Getter
@YamlConfiguration(file = "config.yml")
public class SpawnerConfig {

    @Comment("Enable or disable the Spawners module.")
    @Key("Modules.Spawners.Enabled")
    private boolean enabled = true;

    @Comment({"How to handle spawners that are found in the database but the block at the location is no longer a spawner.",
              "Options:",
              "  SKIP - Just don't load it into memory",
              "  WARN - Don't load it and show a warning in console",
              "  REMOVE - Delete it from the database and log the deletion"})
    @Key("Modules.Spawners.Cleanup Action")
    private CleanupAction cleanupAction = CleanupAction.SKIP;

    @Comment("The maximum stack size for spawners.")
    @Key("Modules.Spawners.Max Stack Size")
    private int maxStackSize = 1000;

    @Comment({"If true, spawner mob names will be automatically translated based on the client's language settings (including <type> placeholders).",
              "Do not place <type> inside a MiniMessage gradient when this is on: translated text has no fixed length on the server, so the gradient may not render.",
              "Note: Spigot has no API for per-client translation here, so this is always forced to false on Spigot."})
    @Key("Modules.Spawners.Auto Translate Names")
    private boolean autoTranslateNames = true;

    public boolean isAutoTranslateNames() {
        return autoTranslateNames && PlatformSupport.supportsAutoTranslation();
    }

    /* Currently Unsupported - Will not show in config
    @Comment("If true, spawner upgrades will be enabled, allowing players to upgrade their spawners.")
    @Key("Modules.Spawners.Upgrades.Enabled")
    private boolean upgradesEnabled = false;

    @Key("Modules.Spawners.Upgrades.Spawn Rate Base Cost")
    private Double spawnRateBaseCost = 1000.0;

    @Key("Modules.Spawners.Upgrades.Max Entities Base Cost")
    private Double maxEntitiesBaseCost = 1500.0;

    @Key("Modules.Spawners.Upgrades.Spawn Range Base Cost")
    private Double spawnRangeBaseCost = 2000.0;

    @Key("Modules.Spawners.Upgrades.Spawn Count Base Cost")
    private Double spawnCountBaseCost = 2500.0;

    @Key("Modules.Spawners.Boosters.Enabled")
    private boolean boostersEnabled = false;
    */

    @Comment("If true, custom entities from other plugins will be supported by spawners.")
    @Key("Modules.Spawners.Custom Entity Support")
    private boolean customEntitySupport = true;

    @Comment("If true, the spawner GUI will be enabled, allowing players to manage spawner upgrades and settings.")
    @Key("Modules.Spawners.GUI.Enabled")
    private boolean guiEnabled = false;

    @Comment("If true, spawners will drop as items when broken.")
    @Key("Modules.Spawners.Drops.To Inventory")
    private boolean dropToInventory = true;

    @Comment("If true, players will need to have a silk touch pickaxe to pick up spawners.")
    @Key("Modules.Spawners.Drops.Silk Touch Required")
    private boolean silkTouchRequired = false;

    @Comment({"World-generated spawners not tracked by UltimateStacker (no DB stack at this location).",
              "When enabled, breaking them can yield the same custom spawner item as /stacker give for the block mob type.",
              "Uses Modules.Spawners.Drops.Silk Touch Required and Modules.Spawners.Drops.To Inventory the same as stacked spawners."})
    @Key("Modules.Spawners.Natural Spawners.Enabled")
    private boolean naturalSpawnersEnabled = false;

    @Comment("If true, players need ultimatestacker.break.natural for the custom natural-spawner break (when Natural Spawners is enabled).")
    @Key("Modules.Spawners.Natural Spawners.Require Permission")
    private boolean naturalSpawnersRequirePermission = true;

    @Comment({"When Require Permission is true and the player lacks ultimatestacker.break.natural:",
              "  CANCEL_AND_MESSAGE - Cancel the break and show a lang message (default).",
              "  ALLOW_VANILLA_BREAK - Do not intercept; vanilla break runs (usually no plugin item)."})
    @Key("Modules.Spawners.Natural Spawners.Without Permission")
    private NaturalSpawnerNoPermissionBehavior naturalSpawnersWithoutPermission = NaturalSpawnerNoPermissionBehavior.CANCEL_AND_MESSAGE;

    @Comment("If true, holograms will be displayed above spawners showing their type and amount.")
    @Key("Modules.Spawners.Holograms.Enabled")
    private boolean hologramsEnabled = true;

    @Comment({"The format of the spawner holograms. Placeholders: <type>, <amount>.",
              "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render."})
    @Key("Modules.Spawners.Holograms.Format")
    private List<String> hologramFormat = new ArrayList<>(List.of("<primary-color><type> <gradient:#9200B7:#137FFF>Spawner x<amount></gradient>"));

    @Comment({"The name of the spawner item. Placeholders: <type>, <amount>.",
              "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render."})
    @Key("Modules.Spawners.Item.Name")
    private String itemName = "<primary-color><type> <gradient:#9200B7:#137FFF>x<amount></gradient> Spawner";

    @Comment({"The lore of the spawner item. Placeholders: <amount>, <type>.",
              "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render."})
    @Key("Modules.Spawners.Item.Lore")
    private List<String> itemLore = new ArrayList<>();

    @Comment("If true, spawned mobs will have their AI disabled when they were spawned from spawners. Gravity still applies.")
    @Key("Modules.Spawners.Spawned Mobs.Disable AI")
    private boolean disableSpawnedAI = true;

    @Comment("If true, spawned Endermen will be prevented from teleporting when there were spawned from spawners.")
    @Key("Modules.Spawners.Spawned Mobs.Disable Enderman Teleport")
    private boolean disableEndermanTeleport = true;

    @Comment("If true, spawned Endermen will be prevented from picking up or placing blocks when there were spawned from spawners.")
    @Key("Modules.Spawners.Spawned Mobs.Disable Enderman Pickup")
    private boolean disableEndermanPickup = true;

    @Comment("If true, players will not be able to change the spawner type using spawn eggs.")
    @Key("Modules.Spawners.Disable Mob Egg Usage")
    private boolean disableMobEggUsage = true;

    @Comment("If true, each spawner will require a spawn egg to be placed.")
    @Key("Modules.Spawners.Require Egg Per Spawner")
    private boolean requireEggPerSpawner = false;
}

