package net.vortexdevelopment.ultimatestacker.config;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;

@Getter
@YamlConfiguration(file = "config.yml")
public class ExperienceConfig  {

    @Comment("Enable or disable the Experience module.")
    @Key("Modules.Experience.Enabled")
    private boolean enabled = true;

    @Comment("The radius to search for other experience orbs to merge with.")
    @Key("Modules.Experience.Merge Radius")
    private double mergeRadius = 5.0;

    @Comment("The maximum valid value regarding experience orbs.")
    @Key("Modules.Experience.Max Value")
    private int maxValue = 50000;

    @Comment("List of worlds where experience orb merging is disabled")
    @Key("Modules.Experience.Disabled Worlds")
    private java.util.List<String> disabledWorlds = new java.util.ArrayList<>();
}
