package com.songoda.ultimatestacker.stack.entity.display;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntity;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.stack.entity.StackedEntityManagerImpl;
import com.songoda.ultimatestacker.config.MobsConfig;
import com.songoda.ultimatestacker.config.item.MobSetting;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class MobNameDisplayHandler {

    private MobNameDisplayHandler() {
    }

    public static void updateName(StackedEntity stackedEntity, MobConfig mobConfig, MobsConfig mobsConfig) {
        LivingEntity entity = stackedEntity.getHostEntity();

        // If entity is player-named, do not overwrite the name
        if (entity.getPersistentDataContainer().has(Keys.CUSTOM_NAMED, PersistentDataType.BYTE)) {
            return;
        }

        boolean isSpawnerMob = entity.getPersistentDataContainer().has(Keys.SPAWNER_MOB, PersistentDataType.BYTE);

        if (stackedEntity.getAmount().compareTo(BigInteger.ONE) <= 0 && !isSpawnerMob) {
            entity.customName(null);
            entity.setCustomNameVisible(false);
            return;
        }

        String format = mobConfig.getStackNameFormat();
        Object typeValue = mobsConfig.getDisplayNameComponent(entity.getType());

        MobSetting setting = mobsConfig.getSettings(entity.getType());
        if (setting != null && setting.getFormat() != null && !setting.getFormat().isEmpty()) {
            format = setting.getFormat();
        }

        List<MiniMessagePlaceholder> placeholders = Lang.createPlaceholders(
                new MiniMessagePlaceholder("amount", stackedEntity.getAmount()),
                MiniMessagePlaceholder.of("type", typeValue)
        );

        Component name = AdventureUtils.formatComponent(
                format,
                placeholders.toArray(new MiniMessagePlaceholder[0])
        );

        entity.customName(name);
        entity.setCustomNameVisible(!mobConfig.isDisplayStackNameOnLookOnly());
    }

    public static void updateNameThrottled(
            StackedEntity targetStack,
            MobConfig mobConfig,
            MobsConfig mobsConfig,
            Map<UUID, Long> lastNameUpdateTick,
            Set<UUID> pendingNameUpdate,
            StackedEntityManagerImpl manager
    ) {
        if (!mobConfig.isDisplayStackInName()) {
            return;
        }
        LivingEntity entity = targetStack.getHostEntity();
        UUID uuid = entity.getUniqueId();
        long currentTick = Bukkit.getCurrentTick();
        Long lastTick = lastNameUpdateTick.get(uuid);

        if (lastTick == null || lastTick != currentTick) {
            lastNameUpdateTick.put(uuid, currentTick);
            updateName(targetStack, mobConfig, mobsConfig);
            return;
        }

        if (pendingNameUpdate.add(uuid)) {
            SchedulerUtils.runEntityTaskLater(UltimateStacker.getInstance(), entity, () -> {
                pendingNameUpdate.remove(uuid);
                if (entity.isValid() && !entity.isDead()) {
                    lastNameUpdateTick.put(uuid, (long) Bukkit.getCurrentTick());
                    StackedEntity currentStack = manager.getStackedEntity(entity);
                    if (currentStack != null) {
                        updateName(currentStack, mobConfig, mobsConfig);
                    }
                } else {
                    lastNameUpdateTick.remove(uuid);
                }
            }, 1L);
        }
    }
}
