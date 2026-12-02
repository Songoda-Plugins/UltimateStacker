package com.songoda.ultimatestacker.stack.block;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.text.hologram.Hologram;
import com.songoda.ultimatestacker.api.modules.stack.block.StackedBlock;
import com.songoda.ultimatestacker.database.entity.BlockStackData;
import com.songoda.ultimatestacker.stack.ValidatedStackLocation;
import org.bukkit.Location;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;
import java.util.Locale;
import java.util.Objects;

public class StackedBlockImpl implements StackedBlock {

    private final BlockStackData data;
    private final ValidatedStackLocation location;
    private final String displayName;
    private Hologram hologram;

    public StackedBlockImpl(BlockStackData data) {
        this.data = Objects.requireNonNull(data, "Block stack data cannot be null");
        this.location = new ValidatedStackLocation(data.getLocation());
        data.setLocation(this.location.toLocation());
        this.displayName = formatDisplayName();
    }

    public StackedBlockImpl(Location location, Material material, BigInteger amount) {
        this(location, material.name(), amount);
    }

    public StackedBlockImpl(Location location, String material, BigInteger amount) {
        this.data = new BlockStackData();
        this.location = new ValidatedStackLocation(location);
        data.setLocation(this.location.toLocation());
        data.setMaterial(material);
        data.setAmount(amount);
        this.displayName = formatDisplayName();
    }

    @Override
    public @NotNull Location getLocation() {
        return location.toLocation();
    }

    public BigInteger getId() {
        return data.getId();
    }

    @Override
    public @NotNull String getMaterial() {
        return Objects.requireNonNull(data.getMaterial(), "Stacked block has no material");
    }

    @Override
    public boolean isCustomBlock() {
        String material = data.getMaterial();
        return material != null && material.contains(":") && Material.matchMaterial(material) == null;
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

    @Override
    public @NotNull String getDisplayName() {
        return displayName;
    }

    @Override
    public Hologram getHologram() {
        requireOwner();
        return hologram;
    }

    public void setHologram(Hologram hologram) {
        requireOwner();
        this.hologram = hologram;
    }

    BlockStackData getData() {
        return data;
    }

    private String formatDisplayName() {
        String material = data.getMaterial();
        if (material == null) {
            return "";
        }
        String name = material.substring(material.indexOf(':') + 1)
                .toLowerCase(Locale.ROOT).replace("_", " ").replace(':', ' ');
        String[] words = name.split(" ");
        StringBuilder formattedName = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                formattedName.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(' ');
            }
        }
        return formattedName.toString().trim();
    }

    private void requireOwner() {
        SchedulerUtils.requireOwnedByCurrentRegion(location.toLocation(), "Stacked block access");
    }
}
