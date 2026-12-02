package com.songoda.ultimatestacker.stack.item;

import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItem;
import com.songoda.ultimatestacker.config.ItemConfig;
import com.songoda.ultimatestacker.config.ItemsConfig;
import com.songoda.ultimatestacker.config.item.ItemSetting;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.math.BigInteger;
import java.util.List;
import java.util.Locale;

@net.vortexdevelopment.vinject.annotation.component.Component
public class ItemNameFormatter {

    @Inject
    private ItemConfig itemConfig;

    @Inject
    private ItemsConfig itemsConfig;

    static String applyOptionalStackSize(String format, BigInteger amount, boolean showStackSizeForSingle) {
        if (amount.equals(BigInteger.ONE) && !showStackSizeForSingle) {
            return format.replaceAll("\\[.*?]", "");
        }
        return format.replace("[", "").replace("]", "");
    }

    public Component formatStackedItemName(ItemStack itemStack, BigInteger amount) {
        String format = itemConfig.getNameFormat();

        ItemSetting setting = itemsConfig.getSettings(itemStack.getType());
        if (setting != null && setting.getFormat() != null && !setting.getFormat().isEmpty()) {
            format = setting.getFormat();
        }
        format = applyOptionalStackSize(format, amount, itemConfig.isShowStackSizeForSingle());

        // Get item type name (can be String or Component)
        Object typeValue = getItemTypeComponent(itemStack);

        String typePlaceholder = "ultimatestacker-item-type";
        List<MiniMessagePlaceholder> placeholders = Lang.createPlaceholders(new MiniMessagePlaceholder("amount", amount));
        Component itemName = null;
        if (typeValue instanceof Component component) {
            format = format.replace("<type>", typePlaceholder);
            placeholders.add(new MiniMessagePlaceholder(typePlaceholder, typePlaceholder));
            itemName = component;
        } else {
            placeholders.add(MiniMessagePlaceholder.of("type", typeValue));
        }

        Component formatted = AdventureUtils.formatComponent(format, placeholders);
        if (itemName != null) {
            formatted = formatted.replaceText(TextReplacementConfig.builder()
                    .matchLiteral(typePlaceholder)
                    .replacement(itemName)
                    .build());
        }
        return formatted;
    }

    public void applyStackedName(StackedItem stackedItem) {
        Item item = stackedItem.getItem();
        ItemSetting setting = itemsConfig.getSettings(item.getItemStack().getType());
        boolean blacklisted = (itemConfig.getDisabledItems() != null
                && itemConfig.getDisabledItems().contains(item.getItemStack().getType()))
                || (itemConfig.getWhitelist() != null && !itemConfig.getWhitelist().isEmpty()
                && !itemConfig.getWhitelist().contains(item.getItemStack().getType()));
        boolean show = itemConfig.isHologramsEnabled()
                && (setting == null || setting.isHasHologram())
                && stackedItem.getAmount().compareTo(BigInteger.valueOf(itemConfig.getMinimumHologramStackSize())) >= 0
                && (stackedItem.getAmount().compareTo(BigInteger.ONE) > 0 || itemConfig.isShowStackSizeForSingle())
                && (!blacklisted || itemConfig.isShowHologramsForBlacklistedItems());
        if (!show) {
            item.customName(null);
            item.setCustomNameVisible(false);
            return;
        }
        Component comp = formatStackedItemName(item.getItemStack(), stackedItem.getAmount());
        item.customName(comp);
        item.setCustomNameVisible(true);
    }

    private Object getItemTypeComponent(ItemStack itemStack) {
        if (itemStack == null) {
            return "Unknown";
        }

        Material material = itemStack.getType();

        // Check for custom name from NBT/model data
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null) {
            if (meta.hasDisplayName()) {
                return meta.displayName();
            }
            if (AdventureUtils.hasItemName(meta)) {
                Component itemName = AdventureUtils.getItemName(meta);
                if (itemName != null) {
                    return itemName;
                }
            }
        }

        if (itemsConfig != null) {
            return itemsConfig.getDisplayNameComponent(material);
        }

        // Fallback to material name
        return formatMaterialName(material);
    }

    private String formatMaterialName(Material material) {
        String name = material.name().toLowerCase(Locale.ROOT).replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder formatted = new StringBuilder();

        for (String word : words) {
            if (!formatted.isEmpty()) {
                formatted.append(" ");
            }
            formatted.append(word.substring(0, 1).toUpperCase(Locale.ROOT))
                    .append(word.substring(1));
        }

        return formatted.toString();
    }

}

