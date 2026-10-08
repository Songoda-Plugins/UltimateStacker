package net.vortexdevelopment.ultimatestacker.config;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.annotation.yaml.YamlCollection;
import net.vortexdevelopment.vinject.annotation.yaml.YamlDirectory;

import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import net.vortexdevelopment.ultimatestacker.loot.LootTable;
import java.util.ArrayList;
import java.util.List;

@Getter
@Component
@YamlDirectory(dir = "LootTables", target = LootTable.class)
public class LootTablesConfig {

    @YamlCollection
    private List<LootTable> tables = new ArrayList<>();
}
