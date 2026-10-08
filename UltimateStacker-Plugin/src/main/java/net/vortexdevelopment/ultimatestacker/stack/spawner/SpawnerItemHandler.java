package net.vortexdevelopment.ultimatestacker.stack.spawner;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.core.compatibility.item.CompatibleItemFlags;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import net.vortexdevelopment.ultimatestacker.config.MobsConfig;
import net.vortexdevelopment.ultimatestacker.config.SpawnerConfig;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import net.vortexdevelopment.ultimatestacker.api.common.Keys;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

@net.vortexdevelopment.vinject.annotation.component.Component
public class SpawnerItemHandler {

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private MobsConfig mobsConfig;

    public void updateSpawnerItemName(ItemMeta meta, EntityType type, BigInteger amount) {
        Object typeValue = mobsConfig.getDisplayNameComponent(type, spawnerConfig.isAutoTranslateNames());
        
        List<MiniMessagePlaceholder> placeholders = new ArrayList<>(Lang.staticPlaceholders);
        placeholders.add(new MiniMessagePlaceholder("amount", amount.toString()));

        if (typeValue instanceof Component comp) {
            placeholders.add(new MiniMessagePlaceholder("type", comp));
        } else {
            placeholders.add(new MiniMessagePlaceholder("type", (String) typeValue));
        }

        AdventureUtils.formatItemName(meta, spawnerConfig.getItemName(), placeholders.toArray(new MiniMessagePlaceholder[0]));

        if (spawnerConfig.getItemLore() != null && !spawnerConfig.getItemLore().isEmpty()) {
            AdventureUtils.formatItemLore(meta, spawnerConfig.getItemLore(), placeholders.toArray(new MiniMessagePlaceholder[0]));
        }
    }

    public ItemStack createSpawnerItem(EntityType type, BigInteger amount) {
        ItemStack item = new ItemStack(org.bukkit.Material.SPAWNER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(
                Keys.SPAWNER_AMOUNT, 
                org.bukkit.persistence.PersistentDataType.STRING,
                amount.toString()
            );
            meta.getPersistentDataContainer().set(
                Keys.SPAWNER_TYPE, 
                org.bukkit.persistence.PersistentDataType.STRING,
                type.name()
            );

            // Hide spawner details on 1.20+
            CompatibleItemFlags.applyAll(meta, CompatibleItemFlags.HIDE_ADDITIONAL_TOOLTIP);
            
            updateSpawnerItemName(meta, type, amount);
            item.setItemMeta(meta);
        }
        return item;
    }
}
