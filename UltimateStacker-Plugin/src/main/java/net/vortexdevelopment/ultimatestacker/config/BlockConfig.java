package net.vortexdevelopment.ultimatestacker.config;

import lombok.Getter;
import net.vortexdevelopment.ultimatestacker.api.common.CleanupAction;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import net.vortexdevelopment.ultimatestacker.stack.block.StackedBlockBreakMode;

import java.util.ArrayList;
import java.util.List;

@Getter
@YamlConfiguration(file = "config.yml")
public class BlockConfig {

    @Comment("Set to false to disable block stacking module")
    @Key("Modules.Blocks.Enabled")
    private boolean enabled = true;

    @Comment({"How to handle blocks that are found in the database but the block at the location is no longer the correct type.",
              "Options:",
              "  SKIP - Just don't load it into memory",
              "  WARN - Don't load it and show a warning in console",
              "  REMOVE - Delete it from the database and log the deletion"})
    @Key("Modules.Blocks.Cleanup Action")
    private CleanupAction cleanupAction = CleanupAction.SKIP;

    @Comment("List of blocks that can be stacked. If empty, all blocks are allowed.")
    @Key("Modules.Blocks.Allowed Blocks")
    private List<String> allowedBlocks = new ArrayList<>(List.of(
            "COAL_BLOCK",
            "IRON_BLOCK",
            "GOLD_BLOCK",
            "DIAMOND_BLOCK",
            "EMERALD_BLOCK",
            "LAPIS_BLOCK",
            "REDSTONE_BLOCK",
            "NETHERITE_BLOCK",
            "COPPER_BLOCK"
    ));

    @Comment("Enable or disable holograms for stacked blocks")
    @Key("Modules.Blocks.Hologram.Enabled")
    private boolean hologramEnabled = true;

    @Comment("Format of the hologram displayed above stacked blocks. Use <block-name> and <amount> as placeholders.")
    @Key("Modules.Blocks.Hologram.Format")
    private List<String> hologramFormat = List.of("<gradient:#9200B7:#137FFF><block-name> x<amount></gradient>");

    @Comment({"Behavior when a player sneak-breaks a stacked block", "Options:",
              "  DROP_ALL - Drops all blocks in the stack",
              "  DROP_ONE - Drops one block from the stack",
    })
    @Key("Modules.Blocks.Sneak Break Behavior")
    private StackedBlockBreakMode sneakBreakBehavior = StackedBlockBreakMode.DROP_ALL;

    @Comment("If true, when a stacked block is broken, items will be dropped directly into the player's inventory if possible.")
    @Key("Modules.Blocks.Drop Directly To Player")
    private boolean dropDirectlyToPlayer = false;
}

