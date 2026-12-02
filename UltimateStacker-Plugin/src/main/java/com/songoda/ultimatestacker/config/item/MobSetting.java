package com.songoda.ultimatestacker.config.item;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;

@Data
@NoArgsConstructor
@AllArgsConstructor
@YamlItem
public class MobSetting {

    @Key("Enabled")
    @NewLineAfter
    private boolean enabled = true;

    @Key("Max Stack Size")
    @NewLineAfter
    private int maxStackSize = -1; // -1 = infinite or global default

    @Key("Display Name")
    @NewLineAfter
    private String displayName;

    @Key("Format")
    @NewLineAfter
    private String format; // Overrides global format if set

    @Key("Loot.Enabled")
    @NewLineAfter
    private volatile boolean customLootEnabled = true;

    @Key("Kill Whole Stack")
    @NewLineAfter
    private boolean killWholeStack = false;

}
