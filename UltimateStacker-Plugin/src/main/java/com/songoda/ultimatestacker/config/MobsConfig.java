package com.songoda.ultimatestacker.config;

import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.config.item.MobSetting;
import net.kyori.adventure.text.Component;
import net.vortexdevelopment.vinject.annotation.lifecycle.OnLoad;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import net.vortexdevelopment.vinject.di.DependencyRepository;
import org.bukkit.entity.EntityType;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@YamlConfiguration(file = "mobs.yml")
public class MobsConfig {

    @Key("Mobs")
    @NewLineAfter
    private Map<String, MobSetting> mobs = new LinkedHashMap<>();
    private transient volatile Map<String, MobSetting> runtimeMobs = Map.of();

    public MobSetting getSettings(EntityType type) {
        return runtimeMobs.get(type.name());
    }

    public String getDisplayName(EntityType type) {
        Object name = getDisplayNameComponent(type);
        if (name instanceof Component comp) {
            return AdventureUtils.toMiniMessage(comp);
        }
        return (String) name;
    }

    public Object getDisplayNameComponent(EntityType type) {
        MobConfig mobConfig = DependencyRepository.getInstance().getDependencyOrNull(MobConfig.class);
        return getDisplayNameComponent(type, mobConfig != null && mobConfig.isAutoTranslateNames());
    }

    public Object getDisplayNameComponent(EntityType type, boolean autoTranslate) {
        MobSetting setting = getSettings(type);

        if (setting != null && setting.getDisplayName() != null && !setting.getDisplayName().isEmpty()) {
            String defaultName = formatEnumName(type.name());
            boolean isDefault = setting.getDisplayName().equals(defaultName);

            if (!isDefault || !autoTranslate) {
                return setting.getDisplayName();
            }
        }

        if (autoTranslate) {
            return Lang.translateMobNameComponent(type);
        }

        return formatEnumName(type.name());
    }

    public String formatEnumName(String name) {
        return Arrays.stream(name.toLowerCase().split("_"))
                .map(s -> s.isEmpty() ? "" : s.substring(0, 1).toUpperCase() + s.substring(1))
                .collect(Collectors.joining(" "));
    }

    @OnLoad
    public void checkAndPopulateMissingMobs() {
        boolean changed = false;
        for (EntityType type : EntityType.values()) {
            if (type.isSpawnable() && type.isAlive()) {
                if (!mobs.containsKey(type.name())) {
                    MobSetting setting = new MobSetting();
                    setting.setEnabled(true);
                    setting.setMaxStackSize(-1);
                    setting.setCustomLootEnabled(true);
                    mobs.put(type.name(), setting);
                    changed = true;
                }
            }
        }

        if (changed) {
            ConfigurationContainer.getInstance().saveConfig(MobsConfig.class);
        }
        runtimeMobs = Collections.unmodifiableMap(new LinkedHashMap<>(mobs));
    }
}
