package net.vortexdevelopment.ultimatestacker.config;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.lifecycle.OnLoad;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import com.songoda.core.hooks.internal.ReloadHook;
import net.vortexdevelopment.ultimatestacker.PlatformSupport;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Getter
@YamlConfiguration(file = "config.yml")
public class MobConfig implements ReloadHook {

    public enum MergeMethod {
        OLDEST,
        YOUNGEST,
        DEFAULT
    }

    @OnLoad
    public void init() {
        validateInstaKillCauses();
    }

    @Comment("The method used to merge mob stacks. OLDEST keeps the first mob, YOUNGEST keeps the latest.")
    @Key("Modules.Mobs.Merge Method")
    private MergeMethod mergeMethod = MergeMethod.OLDEST;

    @Comment("Enable or disable the Mobs module.")
    @Key("Modules.Mobs.Enabled")
    private boolean enabled = true;

    @Comment("The radius in blocks within which mobs will be merged into stacks.")
    @Key("Modules.Mobs.Merge Radius")
    private Double mergeRadius = 8.0;

    @Comment("The maximum number of mobs that can be in a single stack.")
    @Key("Modules.Mobs.Max Stack Size")
    private int maxStackSize = 1000;

    @Comment("If true, the stack amount will be displayed in the mob's name.")
    @Key("Modules.Mobs.Display Stack In Name")
    private boolean displayStackInName = true;

    @Comment({"The format of the stacked mob name. Placeholders: <type>, <amount>.",
            "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render."})
    @Key("Modules.Mobs.Stack Name Format")
    private String stackNameFormat = "<primary-color><type> <gradient:#9200B7:#137FFF>x<amount></gradient>";

    @Comment("If true, the stack name will only be visible when looking at the mob.")
    @Key("Modules.Mobs.Display Stack Name On Look Only")
    private boolean displayStackNameOnLookOnly = false;

    @Comment({"If true, mob names will be automatically translated based on client language (including <type> in the stack name format).",
            "If Auto Translate Names is enabled, keep <type> outside any <gradient>...</gradient> or it won't render.",
            "Note: Spigot has no API for per-client translation here, so this is always forced to false on Spigot."})
    @Key("Modules.Mobs.Auto Translate Names")
    private boolean autoTranslateNames = true;

    public boolean isAutoTranslateNames() {
        return autoTranslateNames && PlatformSupport.supportsAutoTranslation();
    }

    @Comment("Task interval in ticks for checking mobs to stack.")
    @Key("Modules.Mobs.Task.Interval")
    private int taskInterval = 3;

    @Comment("If true, mobs will only stack if they are on the surface (direct sky access).")
    @Key("Modules.Mobs.Checks.Surface Only")
    private boolean stackOnSurfaceOnly = true;

    @Comment("If true, mobs flying downwards will still be considered for stacking.")
    @Key("Modules.Mobs.Checks.Flying Downwards")
    private boolean stackFlyingDownwards = true;

    @Comment("If true, mobs with custom names will also be stacked.")
    @Key("Modules.Mobs.Checks.Stack Custom Named")
    private boolean stackCustomNamed = false;

    @Comment({"List of attributes that must match for two mobs to stack.",
            "In-game list: /ultimatestacker options stacking_checks"})
    @Key("Modules.Mobs.Active Checks")
    private List<String> activeChecks = new ArrayList<>(List.of("AGE", "COLOR", "VARIANT"));

    @Comment("If true, mobs will instantly stack when spawned.")
    @Key("Modules.Mobs.Instant Stacking")
    private boolean instantStacking = true;

    @Comment("Enable or disable the custom loot tables globally.")
    @Key("Modules.Mobs.Loot.Enabled")
    private boolean customLootEnabled = true;

    @Comment("If true, only mobs spawned from spawners will be stacked.")
    @Key("Modules.Mobs.Stack Only From Spawners")
    private boolean stackOnlyFromSpawners = false;

    @Comment("List of Persistent Data Container keys that will prevent an entity from being stacked.")
    @Key("Modules.Mobs.Ignored PDC Keys")
    private List<String> ignoredPdcKeys = new ArrayList<>(Arrays.asList("mynamespace:custom_mob"));

    @Comment({
            "List of death causes that will instantly kill the entire mob stack.",
            "Use Bukkit DamageCause names (e.g. FALL, VOID) and/or PLAYER_KILL for player-credited kills.",
            "In-game list: /ultimatestacker options stack_instakill",
            "Use ! to negate a cause like !PLAYER_KILL"
    })
    @Key("Modules.Mobs.Insta Kill.Causes")
    private List<String> instaKillCauses = new ArrayList<>(Arrays.asList("FALL", "VOID", "FIRE", "LAVA"));

    @Comment("If true, the entire stack will be killed if a player has ever damaged the mob.")
    @Key("Modules.Mobs.Insta Kill.Player Kill If Damaged By Player")
    private boolean playerKillIfDamagedByPlayer = true;

    @Comment("If true, feeding a stacked breedable mob splits one animal into love mode instead of failing to breed.")
    @Key("Modules.Mobs.Breed Split.Enabled")
    private boolean breedSplitEnabled = true;

    @Comment({
            "After a mob is split out for breeding, it cannot merge into stacks for this many ticks (world full time).",
            "Repeated feeding of the same stack is not throttled; each split tracks its own cooldown."
    })
    @Key("Modules.Mobs.Breed Split.Cooldown Ticks")
    private long breedSplitCooldownTicks = 100L;

    @Comment("If true, breed-split feeding is blocked when too many of the same mob type are nearby.")
    @Key("Modules.Mobs.Breed Split.Nearby Limit.Enabled")
    private boolean breedSplitNearbyLimitEnabled = true;

    @Comment("Maximum entities of the same type within the radius (including the mob you click). At or above this, feeding/splitting is blocked.")
    @Key("Modules.Mobs.Breed Split.Nearby Limit.Max Entities")
    private int breedSplitNearbyMaxEntities = 20;

    @Comment("Half-extent in blocks for the nearby limit (passed to getNearbyEntities).")
    @Key("Modules.Mobs.Breed Split.Nearby Limit.Radius")
    private double breedSplitNearbyLimitRadius = 8.0;

    @Comment({
            "If true, stacks remember in-memory breed cooldown slots for animals merged back after breed-split.",
            "When every animal in the stack is on that cooldown, feeding is blocked until one expires (see Stack Breed Cooldown Ticks)."
    })
    @Key("Modules.Mobs.Breed Split.Track Stack Breed Cooldowns")
    private boolean breedSplitTrackStackCooldowns = false;

    @Comment("Ticks (world full time) a mob merged back into a stack waits before it can be breed-split again; similar to vanilla post-breed delay.")
    @Key("Modules.Mobs.Breed Split.Stack Breed Cooldown Ticks")
    private long breedSplitStackBreedCooldownTicks = 6000L;

    @Comment("If true (and stack cooldown tracking is on), count how many breed-split mobs merged back into each stack (memory only).")
    @Key("Modules.Mobs.Breed Split.Track Merged Back Count")
    private boolean breedSplitTrackMergedBackCount = false;

    @Comment("If true, when a stack of baby mobs grows up as one entity, one becomes adult and the rest stay babies in a new stack.")
    @Key("Modules.Mobs.Baby Grow Split.Enabled")
    private boolean babyGrowSplitEnabled = true;

    private static final List<org.bukkit.event.entity.EntityDamageEvent.DamageCause> validatedCauses = new ArrayList<>();
    private static boolean playerKillInstaKill = false;
    private static boolean negatePlayerKillInstaKill = false;

    @Override
    public void onReload() {
        ConfigurationContainer.getInstance().reloadConfig(MobConfig.class);
        validateInstaKillCauses();
    }

    public void validateInstaKillCauses() {
        validatedCauses.clear();
        playerKillInstaKill = false;
        negatePlayerKillInstaKill = false;

        if (instaKillCauses == null) return;

        for (String causeStr : instaKillCauses) {
            String upper = causeStr.toUpperCase();
            if (upper.equals("PLAYER_KILL")) {
                playerKillInstaKill = true;
                continue;
            }
            if (upper.equals("!PLAYER_KILL")) {
                negatePlayerKillInstaKill = true;
                continue;
            }

            try {
                validatedCauses.add(org.bukkit.event.entity.EntityDamageEvent.DamageCause.valueOf(upper));
            } catch (IllegalArgumentException e) {
                // Ignore unknown types and print a warning
                System.out.println("[UltimateStacker] Warning: Unknown insta kill cause '" + causeStr + "' ignored.");
            }
        }
    }

    public boolean isInstaKill(org.bukkit.event.entity.EntityDamageEvent.DamageCause cause, boolean isPlayerKill) {
        if (negatePlayerKillInstaKill && !isPlayerKill) {
            return true;
        }
        if (playerKillInstaKill && isPlayerKill) {
            return true;
        }
        return cause != null && validatedCauses.contains(cause);
    }
}

