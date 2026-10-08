package net.vortexdevelopment.ultimatestacker.stack.entity;

import lombok.Getter;
import net.vortexdevelopment.ultimatestacker.api.UltimateStackerApi;
import net.vortexdevelopment.ultimatestacker.api.common.Keys;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.entity.StackedEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigInteger;

@Getter
public class StackedEntityImpl implements StackedEntity {

    private final LivingEntity entity;
    private BigInteger amount;
    private String customLootTableId;

    public StackedEntityImpl(LivingEntity entity) {
        this.entity = entity;
        this.amount = getAmountFromEntity(entity);
        this.customLootTableId = getLootTableFromEntity(entity);
    }

    public StackedEntityImpl(LivingEntity entity, BigInteger amount) {
        this.entity = entity;
        this.amount = amount;
        this.customLootTableId = getLootTableFromEntity(entity);
        saveAmountToEntity();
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
            return new BigInteger(amountStr);
        } catch (NumberFormatException e) {
            return BigInteger.ONE;
        }
    }

    private String getLootTableFromEntity(Entity entity) {
        if (entity == null) {
            return null;
        }

        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        return pdc.get(Keys.CUSTOM_LOOT_TABLE, PersistentDataType.STRING);
    }

    private void saveAmountToEntity() {
        if (entity == null) {
            System.err.println("[UltimateStacker] Tried to save stack amount to a null entity!");
            return;
        }

        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        pdc.set(Keys.STACK_AMOUNT, PersistentDataType.STRING, amount.toString());
    }

    private void saveLootTableToEntity() {
        if (entity == null) {
            return;
        }
        // Clear PDC
        entity.getPersistentDataContainer().remove(Keys.STACK_AMOUNT); // This line was added based on the provided snippet, though its purpose here is unclear.
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        if (customLootTableId != null) {
            pdc.set(Keys.CUSTOM_LOOT_TABLE, PersistentDataType.STRING, customLootTableId);
        } else {
            pdc.remove(Keys.CUSTOM_LOOT_TABLE);
        }
    }

    @Override
    public void setAmount(BigInteger amount) {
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
    public void addAmount(BigInteger amountToAdd) {
        if (amountToAdd.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount to add cannot be negative");
        }
        this.amount = this.amount.add(amountToAdd);
        saveAmountToEntity();
    }

    @Override
    public void removeAmount(BigInteger amountToRemove) {
        if (amountToRemove.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount to remove cannot be negative");
        }
        if (this.amount.subtract(amountToRemove).compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount cannot be less than zero");
        }
        this.amount = this.amount.subtract(amountToRemove);
        saveAmountToEntity();
    }

    public void setCustomLootTableId(String lootTableId) {
        this.customLootTableId = lootTableId;
        saveLootTableToEntity();
    }
}
