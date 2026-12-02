package com.songoda.ultimatestacker.config;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;

@Getter
@YamlConfiguration(file = "config.yml")
public class StackerConfig {

    @Comment("Enable or disable the Items module.")
    @Key("Modules.Items.Enabled")
    @NewLineAfter
    private boolean itemsEnabled = true;

    @Comment("The global maximum stack size for items.")
    @Key("Modules.Items.Max Stack Size")
    @NewLineAfter
    private int maxItemStackSize = Integer.MAX_VALUE;

    @Comment("Enable or disable the Blocks module.")
    @Key("Modules.Blocks.Enabled")
    @NewLineAfter
    private boolean blocksEnabled = true;

    @Comment("Enable or disable the Mobs module.")
    @Key("Modules.Mobs.Enabled")
    @NewLineAfter
    private boolean mobsEnabled = true;

    @Comment("The global maximum stack size for mobs.")
    @Key("Modules.Mobs.Max Stack Size")
    @NewLineAfter
    private int maxMobStackSize = 1000;

    @Comment("Enable or disable the Spawners module.")
    @Key("Modules.Spawners.Enabled")
    @NewLineAfter
    private boolean spawnersEnabled = true;

    @Comment("The global maximum stack size for spawners.")
    @Key("Modules.Spawners.Max Stack Size")
    @NewLineAfter
    private int maxSpawnerStackSize = 100;

    @Comment("Enable or disable the Experience module.")
    @Key("Modules.Experience.Enabled")
    @NewLineAfter
    private boolean experienceEnabled = true;

    @Comment("The global maximum experience value for an orb.")
    @Key("Modules.Experience.Max Value")
    @NewLineAfter
    private int maxExperienceValue = 50000;

    @Comment({
            "Schedule removal of stacked items and entities.",
            "Period format: <number><unit> (e.g. 15m, 1h, 30s)"
    })
    @Key("Schedules.Remove Stacked Items.Enabled")
    @NewLineAfter
    private boolean removeItemsEnabled = false;

    @Key("Schedules.Remove Stacked Items.Period")
    @NewLineAfter
    private String removeItemsPeriod = "15m";

    @Key("Schedules.Remove Stacked Items.Log")
    @NewLineAfter
    private boolean removeItemsLog = false;

    @Key("Schedules.Remove Stacked Entities.Enabled")
    @NewLineAfter
    private boolean removeEntitiesEnabled = false;

    @Key("Schedules.Remove Stacked Entities.Period")
    @NewLineAfter
    private String removeEntitiesPeriod = "15m";

    @Key("Schedules.Remove Stacked Entities.Log")
    @NewLineAfter
    private boolean removeEntitiesLog = false;
}

