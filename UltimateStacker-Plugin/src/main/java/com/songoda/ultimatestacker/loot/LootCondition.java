package com.songoda.ultimatestacker.loot;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@YamlItem
public class LootCondition {

    @Key("Type")
    @NewLineAfter
    private String type;

    @Key("Value")
    @NewLineAfter
    private String value;

    @Key("Chance")
    @NewLineAfter
    private double chance;

    @Key("Looting Bonus")
    @NewLineAfter
    private double lootingBonus;

    @Key("Terms")
    @NewLineAfter
    private List<LootCondition> terms = new ArrayList<>();

    @Key("Properties")
    @NewLineAfter
    private Map<String, Object> properties = new HashMap<>();

    public LootCondition(String type) {
        this.type = type;
    }
}
