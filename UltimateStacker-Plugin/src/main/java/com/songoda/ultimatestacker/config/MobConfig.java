package com.songoda.ultimatestacker.config;

import com.songoda.ultimatestacker.UltimateStacker;
import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.lifecycle.OnLoad;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.NewLineAfter;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import org.bukkit.NamespacedKey;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Getter
@YamlConfiguration(file = "config.yml")
public class MobConfig {

    private static volatile InstaKillRules instaKillRules = new InstaKillRules(List.of(), false, false);
    @Comment("The method used to merge mob stacks. OLDEST keeps the first mob, YOUNGEST keeps the latest.")
    @Key("Modules.Mobs.Merge Method")
    @NewLineAfter
    private MergeMethod mergeMethod = MergeMethod.OLDEST;
    @Comment("Enable or disable the Mobs module.")
    @Key("Modules.Mobs.Enabled")
    @NewLineAfter
    private boolean enabled = true;
    @Comment("The radius in blocks within which mobs will be merged into stacks. Values are clamped between 0 and 128 blocks.")
    @Key("Modules.Mobs.Merge Radius")
    @NewLineAfter
    private Double mergeRadius = 8.0;
    @Comment("The maximum number of mobs that can be in a single stack.")
    @Key("Modules.Mobs.Max Stack Size")
    @NewLineAfter
    private int maxStackSize = 1000;
    @Key("Modules.Mobs.Minimum Stack Amount")
    @NewLineAfter
    private int minimumStackAmount = 2;
    @Key("Modules.Mobs.Stack Whole Chunk")
    @NewLineAfter
    private boolean stackWholeChunk = false;
    @Comment("Whole-chunk search radius. Clamped to 0-8 for CHUNKS or 0-128 for BLOCKS, according to Radius Unit.")
    @Key("Modules.Mobs.Stack Whole Chunk Radius")
    @NewLineAfter
    private int stackWholeChunkRadius = 1;

    @Comment("Radius unit for whole-chunk searches: CHUNKS or BLOCKS. Migrated legacy settings use BLOCKS to preserve their original search area.")
    @Key("Modules.Mobs.Stack Whole Chunk Radius Unit")
    @NewLineAfter
    private String stackWholeChunkRadiusUnit = "CHUNKS";
    @Key("Modules.Mobs.Max Per Type Stacks Per Chunk")
    @NewLineAfter
    private int maxPerTypeStacksPerChunk = -1;
    @Key("Modules.Mobs.Kill Whole Stack On Death")
    @NewLineAfter
    private boolean killWholeStackOnDeath = false;
    @Key("Modules.Mobs.Loot.Reroll")
    @NewLineAfter
    private boolean rerollCustomDrops = true;
    @Key("Modules.Mobs.Insta Kill.No Experience")
    @NewLineAfter
    private boolean noExperienceForInstantKills = false;
    @Key("Modules.Mobs.Dont Drop Armor")
    @NewLineAfter
    private boolean dontDropArmor = false;
    @Key("Modules.Mobs.Split Checks")
    @NewLineAfter
    private List<String> splitChecks = new ArrayList<>();
    @Key("Modules.Mobs.Stack Reasons")
    @NewLineAfter
    private List<String> stackReasons = new ArrayList<>();
    @Key("Modules.Mobs.Weapons Arent Equipment")
    @NewLineAfter
    private boolean weaponsArentEquipment = false;
    @Key("Modules.Mobs.Realistic Weapon Damage")
    @NewLineAfter
    private boolean realisticWeaponDamage = true;
    @Key("Modules.Mobs.Disable Knockback")
    @NewLineAfter
    private boolean disableKnockback = false;
    @Key("Modules.Mobs.Shear In One Click")
    @NewLineAfter
    private boolean shearInOneClick = false;
    @Key("Modules.Mobs.Enabled Custom Entity Plugins")
    @NewLineAfter
    private List<String> enabledCustomEntityPlugins = new ArrayList<>(List.of("MythicMobs"));
    @Key("Modules.Mobs.Blacklisted Custom Entities")
    @NewLineAfter
    private List<String> blacklistedCustomEntities = new ArrayList<>(List.of("mythicmobs_test"));
    @Key("Modules.Mobs.Disabled Worlds")
    @NewLineAfter
    private List<String> disabledWorlds = new ArrayList<>();
    @Key("Modules.Mobs.Database Purge Days")
    @NewLineAfter
    private int databasePurgeDays = 14;
    @Key("Modules.Mobs.Clear Lag Integration")
    @NewLineAfter
    private boolean clearLagIntegration = false;
    @Comment("If true, the stack amount will be displayed in the mob's name.")
    @Key("Modules.Mobs.Display Stack In Name")
    @NewLineAfter
    private boolean displayStackInName = true;
    @Comment({"The format of the stacked mob name. Placeholders: <type>, <amount>.",
            "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render."})
    @Key("Modules.Mobs.Stack Name Format")
    @NewLineAfter
    private String stackNameFormat = "<primary-color><type> <gradient:#9200B7:#137FFF>x<amount></gradient>";
    @Comment("If true, the stack name will only be visible when looking at the mob.")
    @Key("Modules.Mobs.Display Stack Name On Look Only")
    @NewLineAfter
    private boolean displayStackNameOnLookOnly = false;
    @Comment({"If true, mob names will be automatically translated based on client language (including <type> in the stack name format).",
            "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render."})
    @Key("Modules.Mobs.Auto Translate Names")
    @NewLineAfter
    private boolean autoTranslateNames = true;
    @Comment("Enable or disable the periodic mob stacking task. Instant stacking on spawn is controlled separately.")
    @Key("Modules.Mobs.Task.Enabled")
    @NewLineAfter
    private boolean taskEnabled = true;
    @Comment("Task interval in ticks for checking mobs to stack.")
    @Key("Modules.Mobs.Task.Interval")
    @NewLineAfter
    private int taskInterval = 10;
    @Comment("Log stacking task execution time to the console for performance profiling.")
    @Key("Modules.Mobs.Task.Log Execution Time")
    @NewLineAfter
    private boolean taskLogExecutionTime = false;
    @Comment({"Maximum periodic mob stacking checks dispatched per second across the entire Folia server.",
            "Set to 0 to remove the global limit. Paper ignores this setting."})
    @Key("Modules.Mobs.Task.Max Checks Per Second")
    @NewLineAfter
    private int maxChecksPerSecond = 1000;

    @Comment("If true, non-flying mobs must be on the ground or swimming to stack.")
    @Key("Modules.Mobs.Checks.Surface Only")
    @NewLineAfter
    private boolean stackOnSurfaceOnly = true;

    @Comment("If true, mobs flying downwards will still be considered for stacking.")
    @Key("Modules.Mobs.Checks.Flying Downwards")
    @NewLineAfter
    private boolean stackFlyingDownwards = true;

    @Comment("If true, mobs with custom names will also be stacked.")
    @Key("Modules.Mobs.Checks.Stack Custom Named")
    @NewLineAfter
    private boolean stackCustomNamed = false;

    @Comment({"List of attributes that must match for two mobs to stack.",
            "In-game list: /ultimatestacker options stacking_checks"})
    @Key("Modules.Mobs.Active Checks")
    @NewLineAfter
    private List<String> activeChecks = new ArrayList<>(List.of(
            "AGE", "COLOR", "VARIANT", "NERFED", "TAMED", "ZOMBIE_BABY", "SLIME_SIZE", "PIG_SADDLE",
            "SHEEP_SHEARED", "SNOWMAN_DERPED", "HORSE_CARRYING_CHEST", "HORSE_HAS_ARMOR", "HORSE_HAS_SADDLE",
            "HORSE_JUMP", "VILLAGER_PROFESSION", "LLAMA_STRENGTH", "PUFFERFISH_STATE", "TROPICALFISH_PATTERN",
            "TROPICALFISH_BODY_COLOR", "TROPICALFISH_PATTERN_COLOR", "PHANTOM_SIZE", "HOGLIN_IMMUNE"));

    @Comment("If true, mobs will instantly stack when spawned.")
    @Key("Modules.Mobs.Instant Stacking")
    @NewLineAfter
    private boolean instantStacking = true;

    @Comment("Enable or disable the custom loot tables globally.")
    @Key("Modules.Mobs.Loot.Enabled")
    @NewLineAfter
    private boolean customLootEnabled = true;

    @Comment("If true, only mobs spawned from spawners will be stacked.")
    @Key("Modules.Mobs.Stack Only From Spawners")
    @NewLineAfter
    private boolean stackOnlyFromSpawners = false;

    @Comment("List of Persistent Data Container keys that will prevent an entity from being stacked.")
    @Key("Modules.Mobs.Ignored PDC Keys")
    @NewLineAfter
    private List<String> ignoredPdcKeys = new ArrayList<>(Arrays.asList("mynamespace:custom_mob"));
    private transient Set<NamespacedKey> validatedIgnoredPdcKeys = Set.of();

    @Comment({
            "List of death causes that will instantly kill the entire mob stack.",
            "Use Bukkit DamageCause names (e.g. FALL, VOID) and/or PLAYER_KILL for player-credited kills.",
            "In-game list: /ultimatestacker options stack_instakill",
            "Use ! to negate a cause like !PLAYER_KILL"
    })
    @Key("Modules.Mobs.Insta Kill.Causes")
    @NewLineAfter
    private List<String> instaKillCauses = new ArrayList<>(Arrays.asList("FALL", "VOID", "FIRE", "LAVA"));

    @Comment("If true, the entire stack will be killed if a player has ever damaged the mob.")
    @Key("Modules.Mobs.Insta Kill.Player Kill If Damaged By Player")
    @NewLineAfter
    private boolean playerKillIfDamagedByPlayer = true;

    @Comment("If true, feeding a stacked breedable mob splits one animal into love mode instead of failing to breed.")
    @Key("Modules.Mobs.Breed Split.Enabled")
    @NewLineAfter
    private boolean breedSplitEnabled = true;

    @Comment({
            "After a mob is split out for breeding, it cannot merge into stacks for this many ticks (world full time).",
            "Repeated feeding of the same stack is not throttled; each split tracks its own cooldown."
    })
    @Key("Modules.Mobs.Breed Split.Cooldown Ticks")
    @NewLineAfter
    private long breedSplitCooldownTicks = 100L;

    @Comment("If true, breed-split feeding is blocked when too many of the same mob type are nearby.")
    @Key("Modules.Mobs.Breed Split.Nearby Limit.Enabled")
    @NewLineAfter
    private boolean breedSplitNearbyLimitEnabled = true;

    @Comment("Maximum entities of the same type within the radius (including the mob you click). At or above this, feeding/splitting is blocked.")
    @Key("Modules.Mobs.Breed Split.Nearby Limit.Max Entities")
    @NewLineAfter
    private int breedSplitNearbyMaxEntities = 20;

    @Comment("Half-extent in blocks for the nearby limit (passed to getNearbyEntities).")
    @Key("Modules.Mobs.Breed Split.Nearby Limit.Radius")
    @NewLineAfter
    private double breedSplitNearbyLimitRadius = 8.0;

    @Comment({
            "If true, stacks remember in-memory breed cooldown slots for animals merged back after breed-split.",
            "When every animal in the stack is on that cooldown, feeding is blocked until one expires (see Stack Breed Cooldown Ticks)."
    })
    @Key("Modules.Mobs.Breed Split.Track Stack Breed Cooldowns")
    @NewLineAfter
    private boolean breedSplitTrackStackCooldowns = false;

    @Comment("Ticks (world full time) a mob merged back into a stack waits before it can be breed-split again; similar to vanilla post-breed delay.")
    @Key("Modules.Mobs.Breed Split.Stack Breed Cooldown Ticks")
    @NewLineAfter
    private long breedSplitStackBreedCooldownTicks = 6000L;

    @Comment("If true (and stack cooldown tracking is on), count how many breed-split mobs merged back into each stack (memory only).")
    @Key("Modules.Mobs.Breed Split.Track Merged Back Count")
    @NewLineAfter
    private boolean breedSplitTrackMergedBackCount = false;

    @Comment("If true, when a stack of baby mobs grows up as one entity, one becomes adult and the rest stay babies in a new stack.")
    @Key("Modules.Mobs.Baby Grow Split.Enabled")
    @NewLineAfter
    private boolean babyGrowSplitEnabled = true;

    private static String normalizeActiveCheck(String check) {
        if (check == null) {
            return "";
        }
        String normalized = check.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "IS_TAMED", "ANIMAL_OWNER" -> "TAMED";
            case "SHEEP_COLOR", "WOLF_COLLAR_COLOR", "LLAMA_COLOR" -> "COLOR";
            case "HORSE_STYLE", "RABBIT_TYPE", "PARROT_TYPE", "AXOLOTL_VARIANT", "FROG_VARIANT", "CAT_TYPE",
                 "HORSE_COLOR" -> "VARIANT";
            default -> normalized;
        };
    }

    private static String normalizeSplitCheck(String check) {
        return check == null ? "" : check.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
    }

    @OnLoad
    public void init() {
        stackWholeChunkRadiusUnit = stackWholeChunkRadiusUnit == null ? "CHUNKS" : stackWholeChunkRadiusUnit.trim().toUpperCase(Locale.ROOT);
        if (!stackWholeChunkRadiusUnit.equals("CHUNKS") && !stackWholeChunkRadiusUnit.equals("BLOCKS")) {
            throw new IllegalArgumentException("config.yml entry Modules.Mobs.Stack Whole Chunk Radius Unit must be CHUNKS or BLOCKS");
        }
        normalizeCheckNames();
        validateInstaKillCauses();
        validateIgnoredPdcKeys();
    }

    private void validateIgnoredPdcKeys() {
        Set<NamespacedKey> validatedKeys = new LinkedHashSet<>();
        if (ignoredPdcKeys != null) {
            for (String key : ignoredPdcKeys) {
                if (key == null || key.isBlank()) {
                    continue;
                }

                String normalizedKey = key.trim();
                String[] parts = normalizedKey.split(":", -1);
                try {
                    NamespacedKey parsedKey = switch (parts.length) {
                        case 1 -> NamespacedKey.minecraft(normalizedKey);
                        case 2 -> new NamespacedKey(parts[0], parts[1]);
                        default -> throw new IllegalArgumentException("Expected at most one namespace separator");
                    };
                    validatedKeys.add(parsedKey);
                } catch (IllegalArgumentException exception) {
                    UltimateStacker.getInstance().getLogger().warning(
                            "Invalid ignored PDC key '" + key + "' ignored. Use namespace:key format.");
                }
            }
        }
        validatedIgnoredPdcKeys = Set.copyOf(validatedKeys);
    }

    public boolean isAutoTranslateNames() {
        return autoTranslateNames;
    }

    public void validateInstaKillCauses() {
        List<DamageCause> validatedCauses = new ArrayList<>();
        boolean playerKillInstaKill = false;
        boolean negatePlayerKillInstaKill = false;

        if (instaKillCauses != null) {
            for (String causeStr : instaKillCauses) {
                if (causeStr == null) {
                    continue;
                }
                String upper = causeStr.toUpperCase(Locale.ROOT);
                if (upper.equals("PLAYER_KILL")) {
                    playerKillInstaKill = true;
                    continue;
                }
                if (upper.equals("!PLAYER_KILL")) {
                    negatePlayerKillInstaKill = true;
                    continue;
                }

                try {
                    validatedCauses.add(DamageCause.valueOf(upper));
                } catch (IllegalArgumentException e) {
                    UltimateStacker.getInstance().getLogger().warning("Unknown insta kill cause '" + causeStr + "' ignored.");
                }
            }
        }
        instaKillRules = new InstaKillRules(List.copyOf(validatedCauses), playerKillInstaKill,
                negatePlayerKillInstaKill);
    }

    public boolean isSplitCheckEnabled(String name) {
        return splitChecks != null && splitChecks.stream().anyMatch(check -> normalizeSplitCheck(check).equals(normalizeSplitCheck(name)));
    }

    private transient Set<String> activeChecksSet = Set.of();
    private transient List<String> cachedActiveChecksRef = null;
    private transient Set<String> disabledWorldsSet = Set.of();

    public Set<String> getActiveChecksSet() {
        List<String> current = this.activeChecks;
        if (cachedActiveChecksRef != current) {
            cachedActiveChecksRef = current;
            activeChecksSet = (current != null && !current.isEmpty()) ? Set.copyOf(current) : Set.of();
        }
        return activeChecksSet;
    }

    public boolean isWorldDisabled(String worldName) {
        if (worldName == null || disabledWorlds == null || disabledWorlds.isEmpty()) {
            return false;
        }
        Set<String> set = disabledWorldsSet;
        if (set == null || set.isEmpty()) {
            Set<String> lower = new HashSet<>();
            for (String world : disabledWorlds) {
                if (world != null) {
                    lower.add(world.toLowerCase(Locale.ROOT));
                }
            }
            set = Set.copyOf(lower);
            disabledWorldsSet = set;
        }
        return set.contains(worldName.toLowerCase(Locale.ROOT));
    }

    private void normalizeCheckNames() {
        if (activeChecks != null) {
            activeChecks = activeChecks.stream().map(MobConfig::normalizeActiveCheck).distinct().toList();
            activeChecksSet = Set.copyOf(activeChecks);
        }
        if (splitChecks != null) {
            splitChecks = splitChecks.stream().map(MobConfig::normalizeSplitCheck).distinct().toList();
        }
        if (disabledWorlds != null) {
            Set<String> lower = new HashSet<>();
            for (String world : disabledWorlds) {
                if (world != null) {
                    lower.add(world.toLowerCase(Locale.ROOT));
                }
            }
            disabledWorldsSet = Set.copyOf(lower);
        }
    }

    public boolean isInstaKill(DamageCause cause, boolean isPlayerKill) {
        InstaKillRules rules = instaKillRules;
        if (rules.negatePlayerKillInstaKill() && !isPlayerKill) {
            return true;
        }
        if (rules.playerKillInstaKill() && isPlayerKill) {
            return true;
        }
        return cause != null && rules.validatedCauses().contains(cause);
    }

    public enum MergeMethod {
        OLDEST,
        YOUNGEST,
        DEFAULT
    }

    private record InstaKillRules(List<DamageCause> validatedCauses, boolean playerKillInstaKill,
                                  boolean negatePlayerKillInstaKill) {
    }
}

