package com.songoda.ultimatestacker.converter;

import org.bukkit.Location;

import java.math.BigInteger;

public record StackerSnapshot(Location location, BigInteger amount) {

    public StackerSnapshot {
        location = location == null ? null : location.clone();
    }

    @Override
    public Location location() {
        return location == null ? null : location.clone();
    }
}
