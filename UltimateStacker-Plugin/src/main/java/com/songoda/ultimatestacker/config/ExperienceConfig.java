package com.songoda.ultimatestacker.config;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;

@Getter
@YamlConfiguration(file = "config.yml")
public class ExperienceConfig {

    @Comment("Enable or disable the Experience module.")
    @Key("Modules.Experience.Enabled")
    @NewLineAfter
    private boolean enabled = true;

    @Comment("The radius to search for other experience orbs to merge with.")
    @Key("Modules.Experience.Merge Radius")
    @NewLineAfter
    private double mergeRadius = 5.0;

    @Comment("The maximum valid value regarding experience orbs.")
    @Key("Modules.Experience.Max Value")
    @NewLineAfter
    private int maxValue = 50000;

    @Comment("List of worlds where experience orb merging is disabled")
    @Key("Modules.Experience.Disabled Worlds")
    @NewLineAfter
    private List<String> disabledWorlds = new ArrayList<>();
}
