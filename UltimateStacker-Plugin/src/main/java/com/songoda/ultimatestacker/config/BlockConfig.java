package com.songoda.ultimatestacker.config;

import com.songoda.ultimatestacker.api.common.CleanupAction;
import com.songoda.ultimatestacker.stack.block.StackedBlockBreakMode;
import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;

@Getter
@YamlConfiguration(file = "config.yml")
public class BlockConfig {

    @Comment("Set to false to disable block stacking module")
    @Key("Modules.Blocks.Enabled")
    @NewLineAfter
    private boolean enabled = true;

    @Comment({
            "How to handle stored blocks with invalid locations, missing materials, or a different block at their location.",
            "Missing worlds, non-finite coordinates, and heights outside the world bounds are invalid locations.",
            "Options:",
            "  SKIP - Just don't load it into memory",
            "  WARN - Don't load it and show a warning in console",
            "  REMOVE - Delete it from the database and log the deletion"
    })
    @Key("Modules.Blocks.Cleanup Action")
    @NewLineAfter
    private CleanupAction cleanupAction = CleanupAction.WARN;

    @Comment({
            "List of blocks that can be stacked. If empty, all blocks are allowed.",
            "Custom blocks use their provider ID, for example nexo:custom_block or itemsadder:namespace:custom_block."
    })
    @Key("Modules.Blocks.Allowed Blocks")
    @NewLineAfter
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
    @NewLineAfter
    private boolean hologramEnabled = true;

    @Comment("Format of the hologram displayed above stacked blocks. Use <block-name> and <amount> as placeholders.")
    @Key("Modules.Blocks.Hologram.Format")
    @NewLineAfter
    private List<String> hologramFormat = List.of("<gradient:#9200B7:#137FFF><block-name> x<amount></gradient>");

    @Comment({"Behavior when a player sneak-breaks a stacked block", "Options:",
            "  DROP_ALL - Drops all blocks in the stack",
            "  DROP_ONE - Drops one block from the stack",
            "  FILL_INVENTORY - Removes only as many blocks as fit in the player's inventory",
            "  DIRECT_GIVE - Gives removed blocks to the player and drops any overflow",
    })
    @Key("Modules.Blocks.Sneak Break Behavior")
    @NewLineAfter
    private StackedBlockBreakMode sneakBreakBehavior = StackedBlockBreakMode.DROP_ALL;

    @Comment("If true, when a stacked block is broken, items will be dropped directly into the player's inventory if possible.")
    @Key("Modules.Blocks.Drop Directly To Player")
    @NewLineAfter
    private boolean dropDirectlyToPlayer = false;

    @Comment("If true, right-clicking a stacked block adds the full matching stack from the hand. Sneaking also adds all when false.")
    @Key("Modules.Blocks.Always Add All")
    @NewLineAfter
    private boolean alwaysAddAll = false;

    @Comment("Maximum number of blocks removed from a stack with one sneak-break. Set to 0 or less for no limit.")
    @Key("Modules.Blocks.Max Removable")
    @NewLineAfter
    private int maxRemovable = 64;
}

