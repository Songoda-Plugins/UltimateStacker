package net.vortexdevelopment.ultimatestacker.config;

import lombok.Getter;
import net.kyori.adventure.text.Component;
import net.vortexdevelopment.vinject.annotation.lifecycle.OnLoad;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import net.vortexdevelopment.vinject.di.DependencyRepository;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.lang.Lang;
import net.vortexdevelopment.ultimatestacker.config.item.ItemSetting;
import org.bukkit.Material;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Getter
@YamlConfiguration(file = "items.yml")
public class ItemsConfig {

    @Key("Items")
    private Map<String, ItemSetting> items = new HashMap<>();

    public ItemSetting getSettings(Material material) {
        if (items == null) return null;
        return items.get(material.name());
    }

    public String getDisplayName(Material material) {
        Object name = getDisplayNameComponent(material);
        if (name instanceof Component comp) {
            return AdventureUtils.toMiniMessage(comp);
        }
        return (String) name;
    }

    public Object getDisplayNameComponent(Material material) {
        ItemSetting setting = getSettings(material);
        ItemConfig itemConfig = DependencyRepository.getInstance().getDependencyOrNull(ItemConfig.class);

        if (setting != null && setting.getDisplayName() != null && !setting.getDisplayName().isEmpty()) {
            String defaultName = formatEnumName(material.name());
            boolean isDefault = setting.getDisplayName().equals(defaultName);
            boolean autoTranslate = itemConfig != null && itemConfig.isAutoTranslateNames();

            if (!isDefault || !autoTranslate) {
                return setting.getDisplayName();
            }
        }

        if (itemConfig != null && itemConfig.isAutoTranslateNames()) {
            if (material.isBlock()) {
                return Lang.translateBlockNameComponent(material);
            } else {
                return Lang.translateItemNameComponent(material);
            }
        }

        return formatEnumName(material.name());
    }

    public String formatEnumName(String name) {
        return Arrays.stream(name.toLowerCase().split("_"))
                .map(s -> s.isEmpty() ? "" : s.substring(0, 1).toUpperCase() + s.substring(1))
                .collect(Collectors.joining(" "));
    }

    @OnLoad
    public void checkAndPopulateMissingItems() {
        boolean changed = false;
        for (Material material : Material.values()) {
            if (material.isItem() && !material.isAir()) {
                if (!items.containsKey(material.name())) {
                    ItemSetting setting = new ItemSetting();
                    setting.setEnabled(true);
                    setting.setMaxStackSize(-1);
                    items.put(material.name(), setting);
                    changed = true;
                }
            }
        }

        if (changed) {
            ConfigurationContainer.getInstance().saveConfig(ItemsConfig.class);
        }
    }
}
