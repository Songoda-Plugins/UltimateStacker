package com.songoda.ultimatestacker.stack.entity;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntity;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.math.BigInteger;
import java.util.Objects;

public class StackedEntityImpl implements StackedEntity {

    private final LivingEntity entity;
    @Getter
    private volatile BigInteger amount;
    @Getter
    private volatile String customLootTableId;

    public StackedEntityImpl(LivingEntity entity) {
        this.entity = Objects.requireNonNull(entity, "entity cannot be null");
        requireEntityOwner();
        this.amount = getAmountFromEntity(entity);
        this.customLootTableId = getLootTableFromEntity(entity);
    }

    public StackedEntityImpl(LivingEntity entity, BigInteger amount) {
        this.entity = Objects.requireNonNull(entity, "entity cannot be null");
        requireEntityOwner();
        this.amount = Objects.requireNonNull(amount, "amount cannot be null");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        this.customLootTableId = getLootTableFromEntity(entity);
        saveAmountToEntity();
    }

    @Override
    public @NotNull LivingEntity getHostEntity() {
        requireEntityOwner();
        return entity;
    }

    @Override
    public @NotNull Location getLocation() {
        requireEntityOwner();
        return entity.getLocation().clone();
    }

    private BigInteger getAmountFromEntity(LivingEntity entity) {
        if (entity == null) {
            return BigInteger.ONE;
        }

        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        String amountStr = pdc.get(Keys.STACK_AMOUNT, PersistentDataType.STRING);

        if (amountStr == null) {
            return BigInteger.ONE;
        }

        try {
            BigInteger parsedAmount = new BigInteger(amountStr);
            if (parsedAmount.signum() > 0) {
                return parsedAmount;
            }
        } catch (NumberFormatException e) {
        }
        pdc.set(Keys.STACK_AMOUNT, PersistentDataType.STRING, BigInteger.ONE.toString());
        return BigInteger.ONE;
    }

    private String getLootTableFromEntity(Entity entity) {
        if (entity == null) {
            return null;
        }

        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        return pdc.get(Keys.CUSTOM_LOOT_TABLE, PersistentDataType.STRING);
    }

    private void saveAmountToEntity() {
        requireEntityOwner();
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        pdc.set(Keys.STACK_AMOUNT, PersistentDataType.STRING, amount.toString());
    }

    private void saveLootTableToEntity() {
        requireEntityOwner();
        if (entity == null) {
            return;
        }
        // Clear PDC
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        if (customLootTableId != null) {
            pdc.set(Keys.CUSTOM_LOOT_TABLE, PersistentDataType.STRING, customLootTableId);
        } else {
            pdc.remove(Keys.CUSTOM_LOOT_TABLE);
        }
    }

    @Override
    public void setAmount(@NonNull BigInteger amount) {
        requireEntityOwner();
        Objects.requireNonNull(amount, "amount cannot be null");
        if (amount.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
        if (amount.compareTo(BigInteger.ZERO) == 0) {
            throw new IllegalArgumentException("Amount cannot be zero");
        }
        this.amount = amount;
        saveAmountToEntity();
    }

    @Override
    public void addAmount(@NonNull BigInteger amountToAdd) {
        requireEntityOwner();
        Objects.requireNonNull(amountToAdd, "amountToAdd cannot be null");
        if (amountToAdd.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount to add cannot be negative");
        }
        this.amount = this.amount.add(amountToAdd);
        saveAmountToEntity();
    }

    @Override
    public void removeAmount(@NonNull BigInteger amountToRemove) {
        requireEntityOwner();
        Objects.requireNonNull(amountToRemove, "amountToRemove cannot be null");
        if (amountToRemove.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount to remove cannot be negative");
        }
        if (this.amount.subtract(amountToRemove).compareTo(BigInteger.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must remain greater than zero");
        }
        this.amount = this.amount.subtract(amountToRemove);
        saveAmountToEntity();
    }

    public void setCustomLootTableId(String lootTableId) {
        requireEntityOwner();
        this.customLootTableId = lootTableId;
        saveLootTableToEntity();
    }

    private void requireEntityOwner() {
        SchedulerUtils.requireFoliaOwnedByCurrentRegion(entity, "Stacked entity access");
    }
}
