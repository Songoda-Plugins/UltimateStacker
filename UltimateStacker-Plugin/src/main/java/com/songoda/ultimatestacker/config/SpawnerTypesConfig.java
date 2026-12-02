package com.songoda.ultimatestacker.config;

import net.vortexdevelopment.vinject.annotation.lifecycle.OnLoad;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import org.bukkit.entity.EntityType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@YamlConfiguration(file = "spawners.yml")
public class SpawnerTypesConfig {

    @Key("Spawners")
    @NewLineAfter
    private Map<String, SpawnerTypeSetting> spawners = new LinkedHashMap<>();
    private transient volatile Map<String, SpawnerTypeSetting> runtimeSpawners = Map.of();

    public SpawnerTypeSetting getSettings(EntityType type) {
        return runtimeSpawners.get(type.name());
    }

    @OnLoad
    public void populateMissingTypes() {
        boolean changed = false;
        for (EntityType type : EntityType.values()) {
            if (type.isSpawnable() && type.isAlive() && !spawners.containsKey(type.name())) {
                spawners.put(type.name(), new SpawnerTypeSetting());
                changed = true;
            }
        }
        if (changed) {
            ConfigurationContainer.getInstance().saveConfig(SpawnerTypesConfig.class);
        }
        runtimeSpawners = Collections.unmodifiableMap(new LinkedHashMap<>(spawners));
    }
}
