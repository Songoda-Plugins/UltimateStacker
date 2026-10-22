package com.songoda.ultimatestacker.stack.spawner.handler;

import com.songoda.core.compatibility.item.CompatibleItemFlags;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.config.MobsConfig;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigInteger;
import java.util.List;

@net.vortexdevelopment.vinject.annotation.component.Component
public class SpawnerItemHandler {

    @Inject
    private SpawnerConfig spawnerConfig;

    @Inject
    private MobsConfig mobsConfig;

    public void updateSpawnerItemName(ItemMeta meta, EntityType type, BigInteger amount) {
        Object typeValue = mobsConfig.getDisplayNameComponent(type, spawnerConfig.isAutoTranslateNames());

        List<MiniMessagePlaceholder> placeholders = Lang.createPlaceholders(
                new MiniMessagePlaceholder("amount", amount),
                MiniMessagePlaceholder.of("type", typeValue)
        );

        AdventureUtils.formatItemName(meta, spawnerConfig.getItemName(), placeholders);

        if (spawnerConfig.getItemLore() != null && !spawnerConfig.getItemLore().isEmpty()) {
            AdventureUtils.formatItemLore(meta, spawnerConfig.getItemLore(), placeholders);
        }
    }

    public ItemStack createSpawnerItem(EntityType type, BigInteger amount) {
        ItemStack item = new ItemStack(Material.SPAWNER);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.getPersistentDataContainer().set(
                Keys.SPAWNER_AMOUNT,
                PersistentDataType.STRING,
                amount.toString()
        );
        meta.getPersistentDataContainer().set(
                Keys.SPAWNER_TYPE,
                PersistentDataType.STRING,
                type.name()
        );

        // Hide spawner details on 1.20+
        CompatibleItemFlags.applyAll(meta, CompatibleItemFlags.HIDE_ADDITIONAL_TOOLTIP);

        updateSpawnerItemName(meta, type, amount);
        item.setItemMeta(meta);

        return item;
    }

    public static BigInteger getSpawnerItemAmount(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return BigInteger.ONE;
        }
        return getSpawnerItemAmount(item.getItemMeta().getPersistentDataContainer());
    }

    public static BigInteger getSpawnerItemAmount(PersistentDataContainer container) {
        if (container == null) {
            return BigInteger.ONE;
        }
        if (container.has(Keys.SPAWNER_AMOUNT, PersistentDataType.STRING)) {
            try {
                String amount = container.get(Keys.SPAWNER_AMOUNT, PersistentDataType.STRING);
                return amount != null ? new BigInteger(amount).max(BigInteger.ONE) : BigInteger.ONE;
            } catch (NumberFormatException ignored) {
                // Invalid amount metadata represents a single spawner.
            }
        }
        if (container.has(Keys.SPAWNER_AMOUNT, PersistentDataType.INTEGER)) {
            Integer amount = container.get(Keys.SPAWNER_AMOUNT, PersistentDataType.INTEGER);
            return amount != null ? BigInteger.valueOf(amount).max(BigInteger.ONE) : BigInteger.ONE;
        }
        return BigInteger.ONE;
    }
}
