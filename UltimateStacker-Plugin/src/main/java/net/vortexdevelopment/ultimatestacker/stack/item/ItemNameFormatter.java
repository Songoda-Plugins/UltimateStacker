package net.vortexdevelopment.ultimatestacker.stack.item;

import net.kyori.adventure.text.Component;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.item.StackedItem;
import net.vortexdevelopment.ultimatestacker.config.ItemConfig;
import net.vortexdevelopment.ultimatestacker.config.ItemsConfig;
import net.vortexdevelopment.ultimatestacker.config.item.ItemSetting;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Material;

import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

@net.vortexdevelopment.vinject.annotation.component.Component
public class ItemNameFormatter {

    @Inject
    private ItemConfig itemConfig;

    @Inject
    private ItemsConfig itemsConfig;

    public Component formatStackedItemName(ItemStack itemStack, BigInteger amount) {
        String format = itemConfig.getNameFormat();
        
        ItemSetting setting = itemsConfig.getSettings(itemStack.getType());
        if (setting != null && setting.getFormat() != null && !setting.getFormat().isEmpty()) {
            format = setting.getFormat();
        }

        // Get item type name (can be String or Component)
        Object typeValue = getItemTypeComponent(itemStack);

        List<MiniMessagePlaceholder> placeholders = new ArrayList<>(Lang.staticPlaceholders);
        placeholders.add(new MiniMessagePlaceholder("amount", amount.toString()));
        
        if (typeValue instanceof Component comp) {
            placeholders.add(new MiniMessagePlaceholder("type", comp));
        } else {
            placeholders.add(new MiniMessagePlaceholder("type", (String) typeValue));
        }

        return AdventureUtils.formatComponent(format, placeholders);
    }

    public void applyStackedName(StackedItem stackedItem) {
        Item item = stackedItem.getItem();
        Component comp = formatStackedItemName(item.getItemStack(), stackedItem.getAmount());
        item.setCustomName(AdventureUtils.toLegacy(comp));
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
        String name = material.name().toLowerCase().replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder formatted = new StringBuilder();
        
        for (String word : words) {
            if (!formatted.isEmpty()) {
                formatted.append(" ");
            }
            formatted.append(word.substring(0, 1).toUpperCase())
                    .append(word.substring(1));
        }
        
        return formatted.toString();
    }

}

