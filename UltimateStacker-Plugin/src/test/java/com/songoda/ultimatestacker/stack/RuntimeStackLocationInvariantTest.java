package com.songoda.ultimatestacker.stack;

import com.songoda.ultimatestacker.database.entity.BlockStackData;
import com.songoda.ultimatestacker.stack.block.StackedBlockImpl;
import com.songoda.ultimatestacker.database.entity.SpawnerStackData;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerImpl;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

public class RuntimeStackLocationInvariantTest {

    private final World world = world();

    @Test
    public void newStacksRejectMissingOrInvalidLocations() {
        for (Location location : invalidLocations()) {
            assertThrows(IllegalArgumentException.class, () -> new StackedBlockImpl(location, Material.STONE, BigInteger.ONE));
            assertThrows(IllegalArgumentException.class, () -> new StackedSpawnerImpl(location));
        }
    }

    @Test
    public void storedStacksRejectMissingOrInvalidLocations() {
        for (Location location : invalidLocations()) {
            BlockStackData blockData = new BlockStackData();
            blockData.setLocation(location);
            blockData.setMaterial("STONE");
            SpawnerStackData spawnerData = new SpawnerStackData();
            spawnerData.setLocation(location);

            assertThrows(IllegalArgumentException.class, () -> new StackedBlockImpl(blockData));
            assertThrows(IllegalArgumentException.class, () -> new StackedSpawnerImpl(spawnerData));
        }
    }

    @Test
    public void newStacksSnapshotAndNormalizeTheirLocation() {
        Location original = new Location(world, -1.2, 64.8, 3.9, 90, 45);
        StackedBlockImpl block = new StackedBlockImpl(original, Material.STONE, BigInteger.ONE);
        StackedSpawnerImpl spawner = new StackedSpawnerImpl(original);

        original.setWorld(null);
        original.setX(150);
        original.setY(Double.NaN);
        original.setZ(-200);
        block.getLocation().setWorld(null);
        spawner.getLocation().setX(500);

        assertNormalized(block.getLocation(), -2, 64, 3);
        assertNormalized(spawner.getLocation(), -2, 64, 3);
        assertNotSame(block.getLocation(), block.getLocation());
        assertNotSame(spawner.getLocation(), spawner.getLocation());
    }

    @Test
    public void storedBlockLocationIsNormalizedAndCannotMoveTheRuntimeStack() {
        BlockStackData data = new BlockStackData();
        data.setMaterial("STONE");
        data.setLocation(new Location(world, 12.9, 64.1, -9.1, 35, 25));
        StackedBlockImpl stack = new StackedBlockImpl(data);

        assertNormalized(data.getLocation(), 12, 64, -10);
        data.getLocation().setY(200);
        data.setLocation(null);
        stack.getLocation().setX(400);

        assertNormalized(stack.getLocation(), 12, 64, -10);
    }

    @Test
    public void storedSpawnerLocationIsNormalizedAndCannotMoveTheRuntimeStack() {
        SpawnerStackData data = new SpawnerStackData();
        data.setLocation(new Location(world, 12.9, 64.1, -9.1, 35, 25));
        StackedSpawnerImpl stack = new StackedSpawnerImpl(data);

        assertNormalized(data.getLocation(), 12, 64, -10);
        data.getLocation().setY(200);
        data.setLocation(null);
        stack.getLocation().setX(400);

        assertNormalized(stack.getLocation(), 12, 64, -10);
    }

    @Test
    public void validWorldHeightEdgesAndDisplayFormattingArePreserved() {
        StackedBlockImpl block = new StackedBlockImpl(new Location(world, 0, -64, 0), "custom:polished_dark_stone", BigInteger.ONE);
        StackedSpawnerImpl spawner = new StackedSpawnerImpl(new Location(world, 0, 319.9, 0));

        assertEquals("Polished Dark Stone", block.getDisplayName());
        assertNormalized(block.getLocation(), 0, -64, 0);
        assertNormalized(spawner.getLocation(), 0, 319, 0);
    }

    private Location[] invalidLocations() {
        return new Location[]{
                null,
                new Location(null, 0, 64, 0),
                new Location(world, Double.NaN, 64, 0),
                new Location(world, 0, Double.NaN, 0),
                new Location(world, 0, 64, Double.POSITIVE_INFINITY),
                new Location(world, Double.NEGATIVE_INFINITY, 64, 0),
                new Location(world, 0, -65, 0),
                new Location(world, 0, 320, 0),
                new Location(world, (double) Integer.MAX_VALUE + 1, 64, 0),
                new Location(world, 0, 64, (double) Integer.MIN_VALUE - 1)
        };
    }

    private void assertNormalized(Location location, int x, int y, int z) {
        assertSame(world, location.getWorld());
        assertEquals(x, location.getX(), 0);
        assertEquals(y, location.getY(), 0);
        assertEquals(z, location.getZ(), 0);
        assertEquals(0, location.getYaw(), 0);
        assertEquals(0, location.getPitch(), 0);
    }

    private World world() {
        UUID worldId = UUID.randomUUID();
        return (World) Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[]{World.class}, (instance, method, arguments) -> switch (method.getName()) {
            case "getMinHeight" -> -64;
            case "getMaxHeight" -> 320;
            case "getUID" -> worldId;
            case "getName" -> "runtime-location-test";
            case "equals" -> instance == arguments[0];
            case "hashCode" -> System.identityHashCode(instance);
            default -> throw new AssertionError("Unexpected world access: " + method.getName());
        });
    }
}
