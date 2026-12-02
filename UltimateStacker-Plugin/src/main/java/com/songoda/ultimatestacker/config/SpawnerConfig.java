package com.songoda.ultimatestacker.config;

import com.songoda.ultimatestacker.api.common.CleanupAction;
import com.songoda.ultimatestacker.api.common.NaturalSpawnerNoPermissionBehavior;
import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;

@Getter
@YamlConfiguration(file = "config.yml")
public class SpawnerConfig {

    @Comment("Enable or disable the Spawners module.")
    @Key("Modules.Spawners.Enabled")
    @NewLineAfter
    private boolean enabled = true;

    @Comment({"How to handle stored spawners with invalid locations or a block that is no longer a spawner.",
            "Missing worlds, non-finite coordinates, and heights outside the world bounds are invalid locations.",
            "Options:",
            "  SKIP - Just don't load it into memory",
            "  WARN - Don't load it and show a warning in console",
            "  REMOVE - Delete it from the database and log the deletion"})
    @Key("Modules.Spawners.Cleanup Action")
    @NewLineAfter
    private CleanupAction cleanupAction = CleanupAction.WARN;

    @Comment("The maximum stack size for spawners.")
    @Key("Modules.Spawners.Max Stack Size")
    @NewLineAfter
    private int maxStackSize = 1000;

    @Key("Modules.Spawners.Eggs Convert Spawners")
    @NewLineAfter
    private boolean eggsConvertSpawners = true;

    @Key("Modules.Spawners.Sneak To Receive A Stacked Spawner")
    @NewLineAfter
    private boolean sneakToReceiveStackedSpawner = true;

    @Key("Modules.Spawners.Sneak To Add All")
    @NewLineAfter
    private boolean sneakToAddAll = true;

    @Key("Modules.Spawners.Prevent Spawners From Exploding")
    @NewLineAfter
    private boolean preventSpawnersFromExploding = false;

    @Key("Modules.Spawners.Chance On TNT Explosion")
    @NewLineAfter
    private String tntExplosionDropChance = "100%";

    @Key("Modules.Spawners.Chance On Creeper Explosion")
    @NewLineAfter
    private String creeperExplosionDropChance = "100%";

    @Key("Modules.Spawners.Nerf Spawner Mobs")
    @NewLineAfter
    private boolean nerfSpawnerMobs = false;

    @Comment({"If true, spawner mob names will be automatically translated based on the client's language settings (including <type> placeholders).",
            "Do not place <type> inside a MiniMessage gradient when this is on: translated text has no fixed length on the server, so the gradient may not render."})
    @Key("Modules.Spawners.Auto Translate Names")
    @NewLineAfter
    private boolean autoTranslateNames = true;
    @Comment("If true, custom entities from other plugins will be supported by spawners.")
    @Key("Modules.Spawners.Custom Entity Support")
    @NewLineAfter
    private boolean customEntitySupport = true;

    @Comment("If true, custom spawner crafting recipes from spawner_recipes.yml will be registered.")
    @Key("Modules.Spawners.Recipes.Enabled")
    @NewLineAfter
    private boolean recipesEnabled = false;

    @Comment("If true, spawner upgrades will be enabled, allowing players to upgrade their spawners.")
    @Key("Modules.Spawners.Upgrades.Enabled")
    @NewLineAfter
    private boolean upgradesEnabled = true;

    @Key("Modules.Spawners.Upgrades.Spawn Rate Base Cost")
    @NewLineAfter
    private Double spawnRateBaseCost = 1000.0;

    @Key("Modules.Spawners.Upgrades.Max Entities Base Cost")
    @NewLineAfter
    private Double maxEntitiesBaseCost = 1500.0;

    @Key("Modules.Spawners.Upgrades.Spawn Range Base Cost")
    @NewLineAfter
    private Double spawnRangeBaseCost = 2000.0;

    @Key("Modules.Spawners.Upgrades.Spawn Count Base Cost")
    @NewLineAfter
    private Double spawnCountBaseCost = 2500.0;

    @Comment("If true, the spawner GUI will be enabled, allowing players to manage spawner upgrades and settings.")
    @Key("Modules.Spawners.GUI.Enabled")
    @NewLineAfter
    private boolean guiEnabled = true;

    @Key("Modules.Spawners.Upgrades.Cost Multiplier")
    @NewLineAfter
    private double upgradeCostMultiplier = 1.5;

    @Key("Modules.Spawners.Upgrades.Spawn Rate Max Level")
    @NewLineAfter
    private int spawnRateMaxLevel = 10;

    @Key("Modules.Spawners.Upgrades.Max Entities Max Level")
    @NewLineAfter
    private int maxEntitiesMaxLevel = 26;

    @Key("Modules.Spawners.Upgrades.Spawn Range Max Level")
    @NewLineAfter
    private int spawnRangeMaxLevel = 12;

    @Key("Modules.Spawners.Upgrades.Spawn Count Max Level")
    @NewLineAfter
    private int spawnCountMaxLevel = 12;
    @Comment("If true, spawners will drop as items when broken.")
    @Key("Modules.Spawners.Drops.To Inventory")
    @NewLineAfter
    private boolean dropToInventory = true;
    @Comment("If true, players will need to have a silk touch pickaxe to pick up spawners.")
    @Key("Modules.Spawners.Drops.Silk Touch Required")
    @NewLineAfter
    private boolean silkTouchRequired = false;
    @Comment({"World-generated spawners not tracked by UltimateStacker (no DB stack at this location).",
            "When enabled, breaking them can yield the same custom spawner item as /stacker give for the block mob type.",
            "Uses Modules.Spawners.Drops.Silk Touch Required and Modules.Spawners.Drops.To Inventory the same as stacked spawners."})
    @Key("Modules.Spawners.Natural Spawners.Enabled")
    @NewLineAfter
    private boolean naturalSpawnersEnabled = false;
    @Comment("If true, players need ultimatestacker.break.natural for the custom natural-spawner break (when Natural Spawners is enabled).")
    @Key("Modules.Spawners.Natural Spawners.Require Permission")
    @NewLineAfter
    private boolean naturalSpawnersRequirePermission = true;
    @Comment({"When Require Permission is true and the player lacks ultimatestacker.break.natural:",
            "  CANCEL_AND_MESSAGE - Cancel the break and show a lang message (default).",
            "  ALLOW_VANILLA_BREAK - Do not intercept; vanilla break runs (usually no plugin item)."})
    @Key("Modules.Spawners.Natural Spawners.Without Permission")
    @NewLineAfter
    private NaturalSpawnerNoPermissionBehavior naturalSpawnersWithoutPermission = NaturalSpawnerNoPermissionBehavior.CANCEL_AND_MESSAGE;
    @Comment("If true, holograms will be displayed above spawners showing their type and amount.")
    @Key("Modules.Spawners.Holograms.Enabled")
    @NewLineAfter
    private boolean hologramsEnabled = true;
    @Comment({"The format of the spawner holograms. Placeholders: <type>, <amount>.",
            "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render."})
    @Key("Modules.Spawners.Holograms.Format")
    @NewLineAfter
    private List<String> hologramFormat = new ArrayList<>(List.of("<primary-color><type> <gradient:#9200B7:#137FFF>Spawner x<amount></gradient>"));
    @Comment({"The name of the spawner item. Placeholders: <type>, <amount>.",
            "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render."})
    @Key("Modules.Spawners.Item.Name")
    @NewLineAfter
    private String itemName = "<primary-color><type> <gradient:#9200B7:#137FFF>x<amount></gradient> Spawner";
    @Comment({"The lore of the spawner item. Placeholders: <amount>, <type>.",
            "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render."})
    @Key("Modules.Spawners.Item.Lore")
    @NewLineAfter
    private List<String> itemLore = new ArrayList<>();
    @Comment("If true, spawned mobs will have their AI disabled when they were spawned from spawners. Gravity still applies.")
    @Key("Modules.Spawners.Spawned Mobs.Disable AI")
    @NewLineAfter
    private boolean disableSpawnedAI = true;
    @Comment("If true, spawned Endermen will be prevented from teleporting when there were spawned from spawners.")
    @Key("Modules.Spawners.Spawned Mobs.Disable Enderman Teleport")
    @NewLineAfter
    private boolean disableEndermanTeleport = true;
    @Comment("If true, spawned Endermen will be prevented from picking up or placing blocks when there were spawned from spawners.")
    @Key("Modules.Spawners.Spawned Mobs.Disable Enderman Pickup")
    @NewLineAfter
    private boolean disableEndermanPickup = true;
    @Comment("If true, players will not be able to change the spawner type using spawn eggs.")
    @Key("Modules.Spawners.Disable Mob Egg Usage")
    @NewLineAfter
    private boolean disableMobEggUsage = false;
    @Comment("If true, changing a stacked spawner's type requires one spawn egg per spawner in the stack.")
    @Key("Modules.Spawners.Require Egg Per Spawner")
    @NewLineAfter
    private boolean requireEggPerSpawner = true;

    public boolean isAutoTranslateNames() {
        return autoTranslateNames;
    }
}

