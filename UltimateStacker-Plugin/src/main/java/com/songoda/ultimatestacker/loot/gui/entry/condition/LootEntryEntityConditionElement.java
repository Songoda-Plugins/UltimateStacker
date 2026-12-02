package com.songoda.ultimatestacker.loot.gui.entry.condition;

import com.songoda.core.compatibility.entity.CompatibleEntity;
import com.songoda.core.gui.ItemStackBuilder;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.loot.DropCondition;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryEditorContext;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryEditorElement;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryGuiUtils;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryGuiUtils.SlotCursor;
import com.songoda.ultimatestacker.loot.gui.entry.LootEntryGuiUtils.ValueCondition;
import net.vortexdevelopment.vinject.annotation.component.Element;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.List;

@Element(priority = 200)
public class LootEntryEntityConditionElement implements LootEntryEditorElement {

    @Override
    public void render(LootEntryEditorContext editorContext) {
        SlotCursor slotCursor = new SlotCursor(editorContext);
        LootEntryGuiUtils.addValueConditions(editorContext, slotCursor, List.of(
                new ValueCondition("spawn-reason", context -> true, "SPAWN_REASON:", Material.SPAWNER,
                        Lang.getString("GUI.MobLoot.Editor.Spawn Reason"), "reason",
                        Lang.getString("GUI.MobLoot.Editor.Set Spawn Reason"),
                        Lang.getString("GUI.MobLoot.Editor.Enter Spawn Reason")),
                new ValueCondition("sheep-color", context -> context.isConditionRelevant(DropCondition.SHEEP_COLOR),
                        "SHEEP_COLOR:", Material.WHITE_WOOL,
                        Lang.getString("GUI.MobLoot.Editor.Sheep Color"), "color",
                        Lang.getString("GUI.MobLoot.Editor.Set Sheep Color"),
                        Lang.getString("GUI.MobLoot.Editor.Enter Sheep Color")),
                new ValueCondition("frog-variant", context -> CompatibleEntity.FROG.isSupported()
                        && context.isConditionRelevant(DropCondition.FROG_VARIANT), "FROG_VARIANT:",
                        Material.getMaterial("FROG_SPAWN_EGG"),
                        Lang.getString("GUI.MobLoot.Editor.Frog Variant"), "variant",
                        Lang.getString("GUI.MobLoot.Editor.Set Frog Variant"),
                        Lang.getString("GUI.MobLoot.Editor.Enter Frog Variant")),
                new ValueCondition("axolotl-variant", context -> context.isConditionRelevant(DropCondition.AXOLOTL_VARIANT),
                        "AXOLOTL_VARIANT:", Material.AXOLOTL_SPAWN_EGG,
                        Lang.getString("GUI.MobLoot.Editor.Axolotl Variant"), "variant",
                        Lang.getString("GUI.MobLoot.Editor.Set Axolotl Variant"),
                        Lang.getString("GUI.MobLoot.Editor.Enter Axolotl Variant")),
                new ValueCondition("cat-type", context -> context.isConditionRelevant(DropCondition.CAT_TYPE), "CAT_TYPE:",
                        Material.CAT_SPAWN_EGG,
                        Lang.getString("GUI.MobLoot.Editor.Cat Type"), "type",
                        Lang.getString("GUI.MobLoot.Editor.Set Cat Type"),
                        Lang.getString("GUI.MobLoot.Editor.Enter Cat Type")),
                new ValueCondition("villager-type", context -> context.isConditionRelevant(DropCondition.VILLAGER_TYPE),
                        "VILLAGER_TYPE:", Material.VILLAGER_SPAWN_EGG,
                        Lang.getString("GUI.MobLoot.Editor.Villager Type"), "type",
                        Lang.getString("GUI.MobLoot.Editor.Set Villager Type"),
                        Lang.getString("GUI.MobLoot.Editor.Enter Villager Type")),
                new ValueCondition("villager-profession", context -> context.isConditionRelevant(DropCondition.VILLAGER_PROFESSION),
                        "VILLAGER_PROFESSION:", Material.EMERALD,
                        Lang.getString("GUI.MobLoot.Editor.Villager Profession"), "prof",
                        Lang.getString("GUI.MobLoot.Editor.Set Villager Profession"),
                        Lang.getString("GUI.MobLoot.Editor.Enter Villager Profession")),
                new ValueCondition("mooshroom-variant", context -> context.isConditionRelevant(DropCondition.MOOSHROOM_VARIANT),
                        "MOOSHROOM_VARIANT:", Material.MOOSHROOM_SPAWN_EGG,
                        Lang.getString("GUI.MobLoot.Editor.Mooshroom Variant"), "variant",
                        Lang.getString("GUI.MobLoot.Editor.Set Mooshroom Variant"),
                        Lang.getString("GUI.MobLoot.Editor.Enter Mooshroom Variant")),
                new ValueCondition("parrot-variant", context -> context.isConditionRelevant(DropCondition.PARROT_VARIANT),
                        "PARROT_VARIANT:", Material.PARROT_SPAWN_EGG,
                        Lang.getString("GUI.MobLoot.Editor.Parrot Variant"), "variant",
                        Lang.getString("GUI.MobLoot.Editor.Set Parrot Variant"),
                        Lang.getString("GUI.MobLoot.Editor.Enter Parrot Variant")),
                new ValueCondition("panda-variant", context -> context.isConditionRelevant(DropCondition.PANDA_VARIANT),
                        "PANDA_VARIANT:", Material.PANDA_SPAWN_EGG,
                        Lang.getString("GUI.MobLoot.Editor.Panda Variant"), "variant",
                        Lang.getString("GUI.MobLoot.Editor.Set Panda Variant"),
                        Lang.getString("GUI.MobLoot.Editor.Enter Panda Variant"))
        ));

        if (editorContext.isConditionRelevant(DropCondition.ZOMBIEFIED)) {
            boolean zombified = editorContext.getEntry().hasCondition(DropCondition.ZOMBIEFIED.name());
            ItemStack zombifiedToggleItem = new ItemStackBuilder()
                    .setType(Material.ZOMBIE_VILLAGER_SPAWN_EGG)
                    .setDisplayName(Lang.getString("GUI.MobLoot.Editor.Zombified"),
                            new MiniMessagePlaceholder("enabled", AdventureUtils.formatComponent(
                                    Lang.getString(zombified ? "GUI.MobLoot.Editor.Enabled" : "GUI.MobLoot.Editor.Disabled"))))
                    .build();
            slotCursor.addToggle("zombified", editorContext, DropCondition.ZOMBIEFIED, zombifiedToggleItem);
        }

        slotCursor.savePosition(editorContext);
    }
}
