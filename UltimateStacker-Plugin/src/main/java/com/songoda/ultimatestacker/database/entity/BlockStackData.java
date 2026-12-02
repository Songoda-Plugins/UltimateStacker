package com.songoda.ultimatestacker.database.entity;

import lombok.Data;
import net.vortexdevelopment.vinject.annotation.database.CachedField;
import net.vortexdevelopment.vinject.annotation.database.Column;
import net.vortexdevelopment.vinject.annotation.database.Entity;
import net.vortexdevelopment.vinject.annotation.database.Id;
import org.bukkit.Location;

import java.math.BigInteger;

@Data
@Entity(table = "stacked_blocks")
public class BlockStackData {

    @Id
    private BigInteger id;

    @Column
    private String material;

    @Column
    private Location location;

    @Column(nullable = false)
    private BigInteger amount = BigInteger.ONE;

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
        if (amountToRemove == null || amountToRemove.signum() <= 0) {
            throw new IllegalArgumentException("Amount to remove must be greater than zero");
        }
        if (this.amount.subtract(amountToRemove).signum() <= 0) {
            throw new IllegalArgumentException("Amount must remain greater than zero");
        }
        this.amount = this.amount.subtract(amountToRemove);
    }
}
