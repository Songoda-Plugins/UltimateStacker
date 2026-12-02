package com.songoda.ultimatestacker.stack.spawner;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import com.songoda.ultimatestacker.database.entity.SpawnerStackData;
import com.songoda.ultimatestacker.stack.ValidatedStackLocation;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;
import java.util.Locale;
import java.util.Objects;

public class StackedSpawnerImpl implements StackedSpawner {

    @Getter
    private final SpawnerStackData data;
    private final ValidatedStackLocation location;
    private EntityType entityType;

    public StackedSpawnerImpl(Location location) {
        this.data = new SpawnerStackData();
        this.location = new ValidatedStackLocation(location);
        data.setLocation(this.location.toLocation());
    }

    public StackedSpawnerImpl(SpawnerStackData data) {
        this.data = Objects.requireNonNull(data, "Spawner stack data cannot be null");
        this.location = new ValidatedStackLocation(data.getLocation());
        data.setLocation(this.location.toLocation());
        this.entityType = parseEntityType(data.getPersistentEntityType());
    }

    @Override
    public @NotNull Location getLocation() {
        return location.toLocation();
    }

    public BigInteger getId() {
        return data.getId();
    }

    @Override
    public @NotNull BigInteger getAmount() {
        requireOwner();
        return data.getAmount();
    }

    @Override
    public void setAmount(@NotNull BigInteger amount) {
        requireOwner();
        data.setAmount(amount);
    }

    @Override
    public void addAmount(@NotNull BigInteger amountToAdd) {
        requireOwner();
        data.addAmount(amountToAdd);
    }

    @Override
    public void removeAmount(@NotNull BigInteger amountToRemove) {
        requireOwner();
        data.removeAmount(amountToRemove);
    }

    public double getSpawnRateMultiplier() {
        requireOwner();
        return data.getSpawnRateMultiplier() == null ? 1.0 : data.getSpawnRateMultiplier();
    }

    public void setSpawnRateMultiplier(double spawnRateMultiplier) {
        requireOwner();
        if (!Double.isFinite(spawnRateMultiplier) || spawnRateMultiplier < 1.0) {
            throw new IllegalArgumentException("Spawn rate multiplier must be finite and at least 1.0.");
        }
        data.setSpawnRateMultiplier(spawnRateMultiplier);
    }

    public int getMaxNearbyEntities() {
        requireOwner();
        return data.getMaxNearbyEntities() == null ? 6 : data.getMaxNearbyEntities();
    }

    public void setMaxNearbyEntities(int maxNearbyEntities) {
        requireOwner();
        if (maxNearbyEntities < 1) {
            throw new IllegalArgumentException("Maximum nearby entities must be positive.");
        }
        data.setMaxNearbyEntities(maxNearbyEntities);
    }

    public int getSpawnRange() {
        requireOwner();
        return data.getSpawnRange() == null ? 4 : data.getSpawnRange();
    }

    public void setSpawnRange(int spawnRange) {
        requireOwner();
        if (spawnRange < 1) {
            throw new IllegalArgumentException("Spawn range must be positive.");
        }
        data.setSpawnRange(spawnRange);
    }

    public int getSpawnCount() {
        requireOwner();
        return data.getSpawnCount() == null ? 4 : data.getSpawnCount();
    }

    public void setSpawnCount(int spawnCount) {
        requireOwner();
        if (spawnCount < 1) {
            throw new IllegalArgumentException("Spawn count must be positive.");
        }
        data.setSpawnCount(spawnCount);
    }

    public String getCustomEntityType() {
        requireOwner();
        return data.getCustomEntityType();
    }

    public void setCustomEntityType(String customEntityType) {
        requireOwner();
        data.setCustomEntityType(customEntityType);
    }

    public String getPersistentEntityType() {
        requireOwner();
        return data.getPersistentEntityType();
    }

    public void setPersistentEntityType(String persistentEntityType) {
        requireOwner();
        data.setPersistentEntityType(persistentEntityType);
    }

    public EntityType getEntityType() {
        requireOwner();
        return entityType;
    }

    public void setEntityType(EntityType entityType) {
        requireOwner();
        this.entityType = entityType;
    }

    public Integer getBaseMinSpawnDelay() {
        requireOwner();
        return data.getBaseMinSpawnDelay();
    }

    public Integer getBaseMaxSpawnDelay() {
        requireOwner();
        return data.getBaseMaxSpawnDelay();
    }

    public void setBaseSpawnDelays(int minSpawnDelay, int maxSpawnDelay) {
        requireOwner();
        data.setBaseMinSpawnDelay(minSpawnDelay);
        data.setBaseMaxSpawnDelay(maxSpawnDelay);
    }

    private void requireOwner() {
        SchedulerUtils.requireOwnedByCurrentRegion(location.toLocation(), "Stacked spawner access");
    }

    private EntityType parseEntityType(String typeName) {
        if (typeName == null || typeName.isBlank()) {
            return null;
        }
        try {
            return EntityType.valueOf(typeName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
