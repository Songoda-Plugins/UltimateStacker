package com.songoda.ultimatestacker.config;

import lombok.Data;
import lombok.NoArgsConstructor;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;

@Data
@NoArgsConstructor
@YamlItem
public class SpawnerTypeSetting {

    @Key("Max Stack Size")
    @NewLineAfter
    private int maxStackSize = -1;

    @Key("Display Name")
    @NewLineAfter
    private String displayName;
}
