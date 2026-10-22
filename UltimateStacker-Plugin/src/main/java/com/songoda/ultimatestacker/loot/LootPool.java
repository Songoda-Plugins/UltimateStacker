package com.songoda.ultimatestacker.loot;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class LootPool {

    private double rollsMin = 1;
    private double rollsMax = 1;
    private double bonusRollsMin = 0;
    private double bonusRollsMax = 0;
    private double chance = 1.0;
    private double lootingChanceBonus = 0.0;
    private List<LootEntry> entries = new ArrayList<>();
    private List<String> conditions = new ArrayList<>();
    private List<LootCondition> conditionExpressions = new ArrayList<>();


}
