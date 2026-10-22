package com.songoda.ultimatestacker.stack.block;

import com.songoda.core.text.hologram.Hologram;
import com.songoda.ultimatestacker.api.modules.stack.block.StackedBlock;
import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.math.BigInteger;

final class StackedBlockSnapshot implements StackedBlock {

    private final Location location;
    private final String material;
    private final BigInteger amount;
    private final String displayName;
    private final boolean customBlock;

    StackedBlockSnapshot(StackedBlockImpl stackedBlock) {
        this.location = stackedBlock.getLocation().clone();
        this.material = stackedBlock.getMaterial();
        this.amount = stackedBlock.getData().getAmount();
        this.displayName = stackedBlock.getDisplayName();
        this.customBlock = stackedBlock.isCustomBlock();
    }

    @Override
    public @NonNull Location getLocation() {
        return location.clone();
    }

    @Override
    public @NonNull BigInteger getAmount() {
        return amount;
    }

    @Override
    public void setAmount(@NonNull BigInteger amount) {
        throw new UnsupportedOperationException("A chunk query returns read-only stacked block snapshots.");
    }

    @Override
    public void addAmount(@NonNull BigInteger amountToAdd) {
        throw new UnsupportedOperationException("A chunk query returns read-only stacked block snapshots.");
    }

    @Override
    public void removeAmount(@NonNull BigInteger amountToRemove) {
        throw new UnsupportedOperationException("A chunk query returns read-only stacked block snapshots.");
    }

    @Override
    public Hologram getHologram() {
        return null;
    }

    @Override
    public @NotNull String getDisplayName() {
        return displayName;
    }

    @Override
    public @NotNull String getMaterial() {
        return material;
    }

    @Override
    public boolean isCustomBlock() {
        return customBlock;
    }
}
