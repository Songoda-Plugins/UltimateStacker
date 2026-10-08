package net.vortexdevelopment.ultimatestacker.stack.block;

import lombok.Data;
import net.vortexdevelopment.vinject.annotation.database.CachedField;
import net.vortexdevelopment.vinject.annotation.database.Column;
import net.vortexdevelopment.vinject.annotation.database.Entity;
import net.vortexdevelopment.vinject.annotation.database.Id;
import net.vortexdevelopment.vinject.annotation.lifecycle.OnLoad;
import net.vortexdevelopment.vinject.di.DependencyContainer;
import com.songoda.core.text.hologram.Hologram;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.block.StackedBlock;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.block.StackedBlockManager;
import org.bukkit.Location;
import org.bukkit.Material;

import java.math.BigInteger;

@Data
@Entity(table = "blocks")
public class StackedBlockImpl implements StackedBlock {

    @Id
    private BigInteger id;

    @Column
    private String material;

    @Column
    private Location location;

    @Column(nullable = false)
    private BigInteger amount = BigInteger.ONE;

    private String displayName;
    private Hologram hologram;

    public StackedBlockImpl() {
    }

    // Constructor for creating new stacks (without id)
    public StackedBlockImpl(Location location, Material material, BigInteger amount) {
        this();
        this.location = location;
        this.material = material.name();
        this.amount = amount;
        init();
    }

    @OnLoad
    private void init() {
        this.displayName = formatDisplayName();
    }

    @Override
    public Location getLocation() {
        return new Location(location.getWorld(), location.getX(), location.getY(), location.getZ());
    }

    @Override
    public BigInteger getAmount() {
        return amount;
    }

    @Override
    @CachedField("amount")
    public void setAmount(BigInteger amount) {
        if (amount.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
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
        if (this.amount.subtract(amountToRemove).compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount cannot be less than zero");
        }
        this.amount = this.amount.subtract(amountToRemove);
    }

    @Override
    public Hologram getHologram() {
        return this.hologram;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    private String formatDisplayName() {
        // Transform ITEM_NAME to Item Name
        String name = material.toLowerCase().replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder formattedName = new StringBuilder();
        for (String word : words) {
            formattedName.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return formattedName.toString().trim();
    }
}

