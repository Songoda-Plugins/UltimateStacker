package net.vortexdevelopment.ultimatestacker.config;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import net.vortexdevelopment.ultimatestacker.PlatformSupport;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

@Getter
@YamlConfiguration(file = "config.yml")
public class ItemConfig {

    @Comment("Enable or disable the Items module.")
    @Key("Modules.Items.Enabled")
    private boolean enabled = true;

    @Comment({"The format of the stacked item name. Placeholders: <type>, <amount>.",
              "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render."})
    @Key("Modules.Items.Name Format")
    private String nameFormat = "<primary-color><type> <gradient:#9200B7:#137FFF>x<amount></gradient>";

    @Comment({"If true, item names will be automatically translated based on client language.",
              "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render.",
              "Note: Spigot has no API for per-client translation here, so this is always forced to false on Spigot."})
    @Key("Modules.Items.Auto Translate Names")
    private boolean autoTranslateNames = true;

    public boolean isAutoTranslateNames() {
        return autoTranslateNames && PlatformSupport.supportsAutoTranslation();
    }

    // TODO update tpye to maps, or even separate batch config class
//    @Key("Modules.Items.Per-Item-Type-Names")
//    private List<String> perItemTypeNames = new ArrayList<>();
//
//    @Key("Modules.Items.Nbt Based Names")
//    private List<String> nbtBasedNames = new ArrayList<>();

    @Comment("Enable stacking for non-stackable items such as tools and armor")
    @Key("Modules.Items.Stack Non Stackable Items")
    private boolean stackNonStackableItems = false;

    @Comment("List of item types (material names) that should not be stacked")
    @Key("Modules.Items.Disabled Items")
    private List<Material> disabledItems = new ArrayList<>(
            List.of(
                    Material.BARRIER
            )
    );

    @Comment("List of worlds where item stacking is disabled")
    @Key("Modules.Items.Disabled Worlds")
    private List<String> disabledWorlds = new ArrayList<>(
            List.of(
                    "example_world"
            )
    );
}

