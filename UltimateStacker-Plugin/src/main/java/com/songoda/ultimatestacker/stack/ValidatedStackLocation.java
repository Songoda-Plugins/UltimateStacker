package com.songoda.ultimatestacker.stack;

import org.bukkit.Location;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

/** Immutable block coordinates for a runtime block or spawner stack. */
public final class ValidatedStackLocation {

    private final World world;
    private final int x;
    private final int y;
    private final int z;

    public ValidatedStackLocation(@NotNull Location location) {
        if (location == null) {
            throw new IllegalArgumentException("Location is missing or its stored world could not be resolved");
        }
        if (!Double.isFinite(location.getX()) || !Double.isFinite(location.getY()) || !Double.isFinite(location.getZ())) {
            throw new IllegalArgumentException("Location coordinates must be finite");
        }
        if (Math.floor(location.getX()) < Integer.MIN_VALUE || Math.floor(location.getX()) > Integer.MAX_VALUE
                || Math.floor(location.getZ()) < Integer.MIN_VALUE || Math.floor(location.getZ()) > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Location coordinates exceed the supported block coordinate range");
        }
        try {
            world = location.getWorld();
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Location world is no longer available", exception);
        }
        if (world == null) {
            throw new IllegalArgumentException("Location has no loaded world");
        }
        if (location.getY() < world.getMinHeight() || location.getY() >= world.getMaxHeight()) {
            throw new IllegalArgumentException("Location height is outside world bounds [" + world.getMinHeight()
                    + ", " + world.getMaxHeight() + ")");
        }
        x = location.getBlockX();
        y = location.getBlockY();
        z = location.getBlockZ();
    }

    public @NotNull Location toLocation() {
        return new Location(world, x, y, z);
    }
}
