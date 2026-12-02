package com.songoda.ultimatestacker.config;

import com.songoda.ultimatestacker.loot.LootTable;
import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.annotation.yaml.YamlCollection;
import net.vortexdevelopment.vinject.annotation.yaml.YamlDirectory;

import java.util.ArrayList;
import java.util.List;

@Getter
@Component
@YamlDirectory(dir = "LootTables", target = LootTable.class)
public class LootTablesConfig {

    public static final Object MUTATION_LOCK = new Object();

    @YamlCollection
    private List<LootTable> tables = new ArrayList<>();
}
