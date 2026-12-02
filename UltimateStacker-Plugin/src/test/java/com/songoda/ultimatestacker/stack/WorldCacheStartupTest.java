package com.songoda.ultimatestacker.stack;

import com.songoda.ultimatestacker.stack.block.StackedBlockManagerImpl;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerManagerImpl;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.assertEquals;

public class WorldCacheStartupTest {

    private Object previousServer;
    private final List<World> worlds = List.of(world("world"), world("world_nether"));

    @Before
    public void installServer() throws Exception {
        previousServer = field(Bukkit.class, "server").get(null);
        field(Bukkit.class, "server").set(null, proxy(Server.class, (instance, method, args) -> {
            if (method.getName().equals("getWorlds")) {
                return worlds;
            }
            return defaultValue(method.getReturnType());
        }));
    }

    @After
    public void restoreServer() throws Exception {
        field(Bukkit.class, "server").set(null, previousServer);
    }

    @Test
    public void startupLoadsEveryCurrentlyLoadedWorld() {
        List<World> blockWorldLoads = new ArrayList<>();
        List<World> spawnerWorldLoads = new ArrayList<>();
        StackedBlockManagerImpl blocks = new StackedBlockManagerImpl() {
            @Override
            public void loadWorld(World world) {
                blockWorldLoads.add(world);
            }
        };
        StackedSpawnerManagerImpl spawners = new StackedSpawnerManagerImpl() {
            @Override
            public void loadWorld(World world) {
                spawnerWorldLoads.add(world);
            }
        };

        blocks.loadLoadedWorlds();
        spawners.loadLoadedWorlds();

        assertEquals(worlds, blockWorldLoads);
        assertEquals(worlds, spawnerWorldLoads);
    }

    @Test
    public void worldLoadAndUnloadEventsDelegateToTheirManagers() {
        List<World> blockWorldLoads = new ArrayList<>();
        List<World> blockWorldUnloads = new ArrayList<>();
        List<World> spawnerWorldLoads = new ArrayList<>();
        List<World> spawnerWorldUnloads = new ArrayList<>();
        StackedBlockManagerImpl blocks = new StackedBlockManagerImpl() {
            @Override
            public void loadWorld(World world) {
                blockWorldLoads.add(world);
            }

            @Override
            public void unloadWorld(World world) {
                blockWorldUnloads.add(world);
            }
        };
        StackedSpawnerManagerImpl spawners = new StackedSpawnerManagerImpl() {
            @Override
            public void loadWorld(World world) {
                spawnerWorldLoads.add(world);
            }

            @Override
            public void unloadWorld(World world) {
                spawnerWorldUnloads.add(world);
            }
        };

        WorldLoadEvent loadEvent = new WorldLoadEvent(worlds.get(0));
        blocks.onWorldLoad(loadEvent);
        spawners.onWorldLoad(loadEvent);

        WorldUnloadEvent cancelledUnload = new WorldUnloadEvent(worlds.get(0));
        cancelledUnload.setCancelled(true);
        blocks.onWorldUnload(cancelledUnload);
        spawners.onWorldUnload(cancelledUnload);

        WorldUnloadEvent unloadEvent = new WorldUnloadEvent(worlds.get(1));
        blocks.onWorldUnload(unloadEvent);
        spawners.onWorldUnload(unloadEvent);

        assertEquals(List.of(worlds.get(0)), blockWorldLoads);
        assertEquals(List.of(worlds.get(0)), spawnerWorldLoads);
        assertEquals(List.of(worlds.get(1)), blockWorldUnloads);
        assertEquals(List.of(worlds.get(1)), spawnerWorldUnloads);
    }

    private static World world(String name) {
        UUID uid = UUID.nameUUIDFromBytes(name.getBytes());
        return proxy(World.class, (instance, method, args) -> switch (method.getName()) {
            case "getName" -> name;
            case "getUID" -> uid;
            case "toString" -> name;
            default -> defaultValue(method.getReturnType());
        });
    }

    private static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive() || type == void.class) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == long.class) {
            return 0L;
        }
        return 0;
    }
}
