package net.vortexdevelopment.ultimatestacker.stack.spawner;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.vortexdevelopment.vinject.annotation.database.CachedField;
import net.vortexdevelopment.vinject.annotation.database.Column;
import net.vortexdevelopment.vinject.annotation.database.Entity;
import net.vortexdevelopment.vinject.annotation.database.Id;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.math.BigInteger;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity(table = "spawners")
public class StackedSpawnerImpl implements StackedSpawner {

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

    @Column(name = "custom_entity_type")
    private String customEntityType; // e.g. from MythicMobs or other plugins

    @Column
    private Location location; // world, x, y, z - Serialized by SongodaCore

    @Column(name = "persistent_entity_type")
    private String persistentEntityType;

    private transient org.bukkit.entity.EntityType entityType;

    @Override
    @CachedField("amount")
    public void setAmount(BigInteger amount) {
        if (amount.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
        // Disallow setting the amount to 0, min value is 1
        if (amount.compareTo(BigInteger.ZERO) == 0) {
            throw new IllegalArgumentException("Amount cannot be zero");
        }
        this.amount = amount;
    }

    @Override
    @CachedField("amount")
    public void addAmount(BigInteger amountToAdd) {
        if (amountToAdd.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount to add cannot be negative");
        }
        this.amount = this.amount.add(amountToAdd);
    }

    @Override
    @CachedField("amount")
    public void removeAmount(BigInteger amountToRemove) {
        if (amountToRemove.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount to remove cannot be negative");
        }
        // Disallow setting the amount to 0 or negative, min value is 1
        if (this.amount.subtract(amountToRemove).compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount cannot be less than zero");
        }
        this.amount = this.amount.subtract(amountToRemove);
    }
}

