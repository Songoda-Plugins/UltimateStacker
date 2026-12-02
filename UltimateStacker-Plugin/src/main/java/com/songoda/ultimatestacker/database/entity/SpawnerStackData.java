package com.songoda.ultimatestacker.database.entity;

import lombok.Data;
import net.vortexdevelopment.vinject.annotation.database.CachedField;
import net.vortexdevelopment.vinject.annotation.database.Column;
import net.vortexdevelopment.vinject.annotation.database.Entity;
import net.vortexdevelopment.vinject.annotation.database.Id;
import org.bukkit.Location;

import java.math.BigInteger;

@Data
@Entity(table = "stacked_spawners")
public class SpawnerStackData {

    @Id
    private BigInteger id;

    @Column(nullable = false)
    private BigInteger amount = BigInteger.ONE;

    @Column(name = "spawn_rate_multiplier")
    private Double spawnRateMultiplier = 1.0;

    @Column(name = "max_nearby_entities")
    private Integer maxNearbyEntities = 6;

    @Column(name = "spawn_range")
    private Integer spawnRange = 4;

    @Column(name = "spawn_count")
    private Integer spawnCount = 4;

    @Column(name = "base_min_spawn_delay")
    private Integer baseMinSpawnDelay;

    @Column(name = "base_max_spawn_delay")
    private Integer baseMaxSpawnDelay;

    @Column(name = "custom_entity_type")
    private String customEntityType;

    @Column
    private Location location;

    @Column(name = "persistent_entity_type")
    private String persistentEntityType;

    public Location getLocation() {
        return location == null ? null : location.clone();
    }

    public void setLocation(Location location) {
        this.location = location == null ? null : location.clone();
    }

    @CachedField("amount")
    public void setAmount(BigInteger amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        this.amount = amount;
    }

    @CachedField("amount")
    public void addAmount(BigInteger amountToAdd) {
        if (amountToAdd == null || amountToAdd.signum() < 0) {
            throw new IllegalArgumentException("Amount to add cannot be negative");
        }
        this.amount = this.amount.add(amountToAdd);
    }

    @CachedField("amount")
    public void removeAmount(BigInteger amountToRemove) {
        if (amountToRemove == null || amountToRemove.signum() < 0) {
            throw new IllegalArgumentException("Amount to remove cannot be negative");
        }
        if (this.amount.subtract(amountToRemove).signum() <= 0) {
            throw new IllegalArgumentException("Amount must remain greater than zero");
        }
        this.amount = this.amount.subtract(amountToRemove);
    }
}
