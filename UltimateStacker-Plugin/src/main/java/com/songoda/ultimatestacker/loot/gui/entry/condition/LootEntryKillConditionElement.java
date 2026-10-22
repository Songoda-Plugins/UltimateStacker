package com.songoda.ultimatestacker.loot.gui.entry.condition;

import com.songoda.core.compatibility.entity.CompatibleEntity;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.loot.DropCondition;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryEditorContext;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryEditorElement;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryGuiUtils;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryGuiUtils.ConditionToggle;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryGuiUtils.SlotCursor;
import net.vortexdevelopment.vinject.annotation.component.Element;
import org.bukkit.Material;

import java.util.List;

@Element(priority = 100)
public class LootEntryKillConditionElement implements LootEntryEditorElement {

    @Override
    public void render(LootEntryEditorContext editorContext) {
        SlotCursor slotCursor = new SlotCursor(editorContext);
        LootEntryGuiUtils.addConditionToggles(editorContext, slotCursor, List.of(
                new ConditionToggle("killed-by-skeleton", context -> context.isConditionRelevant(DropCondition.SKELETON_SHOT),
                        DropCondition.SKELETON_SHOT, Material.SKELETON_SKULL,
                        Lang.getString("GUI.MobLoot.Editor.Killed by Skeleton")),
                new ConditionToggle("killed-by-charged-creeper", context -> context.isConditionRelevant(DropCondition.CHARGED_CREEPER),
                        DropCondition.CHARGED_CREEPER, Material.CREEPER_HEAD,
                        Lang.getString("GUI.MobLoot.Editor.Killed by Charged Creeper")),
                new ConditionToggle("must-be-on-fire", context -> true, DropCondition.ON_FIRE, Material.FLINT_AND_STEEL,
                        Lang.getString("GUI.MobLoot.Editor.Must be On Fire")),
                new ConditionToggle("killed-by-fire-aspect", context -> true, DropCondition.KILLED_BY_FIRE_ASPECT, Material.BLAZE_POWDER,
                        Lang.getString("GUI.MobLoot.Editor.Killed by Fire Aspect")),
                new ConditionToggle("killed-by-frog", context -> CompatibleEntity.FROG.isSupported()
                        && context.isConditionRelevant(DropCondition.KILLED_BY_FROG), DropCondition.KILLED_BY_FROG,
                        Material.getMaterial("FROG_SPAWN_EGG"),
                        Lang.getString("GUI.MobLoot.Editor.Killed by Frog")),
                new ConditionToggle("killed-by-warm-frog", context -> CompatibleEntity.FROG.isSupported()
                        && context.isConditionRelevant(DropCondition.KILLED_BY_FROG), DropCondition.FROG_WARM,
                        Material.getMaterial("OCHRE_FROGLIGHT"),
                        Lang.getString("GUI.MobLoot.Editor.Killed by Warm Frog")),
                new ConditionToggle("killed-by-cold-frog", context -> CompatibleEntity.FROG.isSupported()
                        && context.isConditionRelevant(DropCondition.KILLED_BY_FROG), DropCondition.FROG_COLD,
                        Material.getMaterial("VERDANT_FROGLIGHT"),
                        Lang.getString("GUI.MobLoot.Editor.Killed by Cold Frog")),
                new ConditionToggle("killed-by-temperate-frog", context -> CompatibleEntity.FROG.isSupported()
                        && context.isConditionRelevant(DropCondition.KILLED_BY_FROG), DropCondition.FROG_TEMPERATE,
                        Material.getMaterial("PEARLESCENT_FROGLIGHT"),
                        Lang.getString("GUI.MobLoot.Editor.Killed by Temperate Frog")),
                new ConditionToggle("raid-captain-only", context -> context.isConditionRelevant(DropCondition.RAID_CAPTAIN),
                        DropCondition.RAID_CAPTAIN, Material.WHITE_BANNER,
                        Lang.getString("GUI.MobLoot.Editor.Raid Captain Only"))
        ));
        slotCursor.savePosition(editorContext);
    }
}
