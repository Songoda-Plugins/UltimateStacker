package com.songoda.ultimatestacker.config;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

@Getter
@YamlConfiguration(file = "config.yml")
public class ItemConfig {

    @Comment("Enable or disable the Items module.")
    @Key("Modules.Items.Enabled")
    @NewLineAfter
    private boolean enabled = true;

    @Comment({"The format of the stacked item name. Placeholders: <type>, <amount>.",
            "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render."})
    @Key("Modules.Items.Name Format")
    @NewLineAfter
    private String nameFormat = "<primary-color><type> <gradient:#9200B7:#137FFF>x<amount></gradient>";

    @Key("Modules.Items.Max Stack Size")
    @NewLineAfter
    private int maxStackSize = 512;

    @Key("Modules.Items.Holograms.Enabled")
    @NewLineAfter
    private boolean hologramsEnabled = true;

    @Key("Modules.Items.Holograms.Minimum Stack Size")
    @NewLineAfter
    private int minimumHologramStackSize = 0;

    @Key("Modules.Items.Holograms.Show For Blacklisted Items")
    @NewLineAfter
    private boolean showHologramsForBlacklistedItems = true;

    @Key("Modules.Items.Name Format Reset")
    @NewLineAfter
    private boolean resetItemNameFormat = true;

    @Key("Modules.Items.Stack With Newest")
    @NewLineAfter
    private boolean stackWithNewest = false;

    @Key("Modules.Items.Whitelist")
    @NewLineAfter
    private List<Material> whitelist = new ArrayList<>();

    @Key("Modules.Items.Show Stack Size For Single")
    @NewLineAfter
    private boolean showStackSizeForSingle = false;

    @Comment({"If true, item names will be automatically translated based on client language.",
            "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render."})
    @Key("Modules.Items.Auto Translate Names")
    @NewLineAfter
    private boolean autoTranslateNames = true;

    @Comment("Enable stacking for non-stackable items such as tools and armor")
    @Key("Modules.Items.Stack Non Stackable Items")
    @NewLineAfter
    private boolean stackNonStackableItems = false;

    @Comment("List of item types (material names) that should not be stacked")
    @Key("Modules.Items.Disabled Items")
    @NewLineAfter
    private List<Material> disabledItems = new ArrayList<>(
            List.of(
                    Material.BARRIER
            )
    );
    @Comment("List of worlds where item stacking is disabled")
    @Key("Modules.Items.Disabled Worlds")
    @NewLineAfter
    private List<String> disabledWorlds = new ArrayList<>(
            List.of(
                    "example_world"
            )
    );
}

