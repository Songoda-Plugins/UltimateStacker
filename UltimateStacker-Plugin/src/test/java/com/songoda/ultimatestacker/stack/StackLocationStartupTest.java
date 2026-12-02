package com.songoda.ultimatestacker.stack;

import com.songoda.core.SongodaPlugin;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.common.CleanupAction;
import com.songoda.ultimatestacker.config.BlockConfig;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.database.repository.SpawnerRepository;
import com.songoda.ultimatestacker.database.repository.StackedBlockRepository;
import com.songoda.ultimatestacker.database.entity.BlockStackData;
import com.songoda.ultimatestacker.stack.block.StackedBlockImpl;
import com.songoda.ultimatestacker.stack.block.StackedBlockManagerImpl;
import com.songoda.ultimatestacker.database.entity.SpawnerStackData;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerImpl;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerManagerImpl;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginLogger;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static com.songoda.ultimatestacker.fixture.UnwiredFixture.createUnwiredFixture;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

@RunWith(Parameterized.class)
public class StackLocationStartupTest {

    private enum Kind {
        BLOCK, SPAWNER
    }

    @Parameterized.Parameters(name = "{0}")
    public static Collection<Object[]> managers() {
        return List.of(new Object[]{Kind.BLOCK}, new Object[]{Kind.SPAWNER});
    }

    private final Kind kind;
    private final List<Object> rows = new ArrayList<>();
    private final List<Object> deleted = new ArrayList<>();
    private final List<Runnable> validations = new ArrayList<>();
    private final List<LogRecord> logs = new ArrayList<>();
    private final UUID worldId = UUID.randomUUID();
    private Object previousServer;
    private Object previousPlugin;
    private Object previousFolia;
    private Object manager;
    private Object config;
    private World world;
    private boolean failDelete;

    public StackLocationStartupTest(Kind kind) {
        this.kind = kind;
    }

    @Before
    public void installServer() throws Exception {
        previousServer = field(Bukkit.class, "server").get(null);
        previousPlugin = field(SongodaPlugin.class, "instance").get(null);
        previousFolia = field(SchedulerUtils.class, "isFolia").get(null);
        field(SchedulerUtils.class, "isFolia").set(null, false);

        Handler capture = new Handler() {
            @Override
            public void publish(LogRecord record) {
                logs.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(capture);
        world = proxy(World.class, (instance, method, args) -> switch (method.getName()) {
            case "getName" -> "world";
            case "getUID" -> worldId;
            case "getMinHeight" -> -64;
            case "getMaxHeight" -> 320;
            case "getBlockAt", "getChunkAt" -> throw new AssertionError("Startup must defer live block access to its location owner");
            default -> defaultValue(method.getReturnType());
        });
        BukkitTask task = proxy(BukkitTask.class, (instance, method, args) -> defaultValue(method.getReturnType()));
        BukkitScheduler scheduler = proxy(BukkitScheduler.class, (instance, method, args) -> {
            if (method.getName().equals("runTask")) {
                validations.add((Runnable) args[1]);
                return task;
            }
            return defaultValue(method.getReturnType());
        });
        field(Bukkit.class, "server").set(null, proxy(Server.class, (instance, method, args) -> switch (method.getName()) {
            case "getLogger" -> logger;
            case "getScheduler" -> scheduler;
            case "isPrimaryThread" -> true;
            case "getWorld" -> world;
            case "getWorlds" -> List.of(world);
            case "getBukkitVersion", "getVersion" -> "1.18.2-R0.1-SNAPSHOT";
            default -> defaultValue(method.getReturnType());
        }));

        Field unsafe = field(Unsafe.class, "theUnsafe");
        UltimateStacker plugin = (UltimateStacker) ((Unsafe) unsafe.get(null)).allocateInstance(UltimateStacker.class);
        field(JavaPlugin.class, "description").set(plugin, new PluginDescriptionFile("UltimateStacker", "test", UltimateStacker.class.getName()));
        field(JavaPlugin.class, "server").set(plugin, Bukkit.getServer());
        PluginLogger pluginLogger = new PluginLogger(plugin);
        pluginLogger.setUseParentHandlers(false);
        pluginLogger.addHandler(capture);
        field(JavaPlugin.class, "logger").set(plugin, pluginLogger);
        field(SongodaPlugin.class, "instance").set(null, plugin);

        if (kind == Kind.BLOCK) {
            manager = createUnwiredFixture(StackedBlockManagerImpl.class);
            config = createUnwiredFixture(BlockConfig.class);
            field(manager.getClass(), "blockConfig").set(manager, config);
            field(manager.getClass(), "blockRepository").set(manager, proxy(StackedBlockRepository.class, this::repositoryCall));
        } else {
            manager = createUnwiredFixture(StackedSpawnerManagerImpl.class);
            config = createUnwiredFixture(SpawnerConfig.class);
            field(manager.getClass(), "spawnerConfig").set(manager, config);
            field(manager.getClass(), "spawnerRepository").set(manager, proxy(SpawnerRepository.class, this::repositoryCall));
        }
    }

    @After
    public void restoreServer() throws Exception {
        field(Bukkit.class, "server").set(null, previousServer);
        field(SongodaPlugin.class, "instance").set(null, previousPlugin);
        field(SchedulerUtils.class, "isFolia").set(null, previousFolia);
    }

    @Test
    public void cleanupDefaultsToWarning() {
        assertEquals(CleanupAction.WARN, kind == Kind.BLOCK
                ? ((BlockConfig) config).getCleanupAction() : ((SpawnerConfig) config).getCleanupAction());
    }

    @Test
    public void warningRetainsInvalidRowAndLoadsLaterValidRow() throws Exception {
        addRow(1, null);
        addValidRow();

        loadCache();

        assertValidRowLoaded();
        assertTrue(deleted.isEmpty());
        assertEquals(1, logs.size());
        assertEquals(Level.WARNING, logs.get(0).getLevel());
        assertTrue(logs.get(0).getMessage().contains(tableName()));
        assertTrue(logs.get(0).getMessage().contains("ID 1"));
        assertTrue(logs.get(0).getMessage().contains("Location"));
        assertTrue(logs.get(0).getMessage().contains("retained"));
    }

    @Test
    public void skipRetainsInvalidRowWithoutLogging() throws Exception {
        cleanupAction(CleanupAction.SKIP);
        addRow(1, null);
        addValidRow();

        loadCache();

        assertValidRowLoaded();
        assertTrue(deleted.isEmpty());
        assertTrue(logs.isEmpty());
    }

    @Test
    public void removeDeletesOnlyInvalidRow() throws Exception {
        cleanupAction(CleanupAction.REMOVE);
        Object invalid = addRow(1, null);
        addValidRow();

        loadCache();

        assertValidRowLoaded();
        assertEquals(1, deleted.size());
        assertSame(invalid, deleted.get(0));
    }

    @Test
    public void failedDeletionStillExcludesInvalidRowAndLoadsLaterRows() throws Exception {
        cleanupAction(CleanupAction.REMOVE);
        failDelete = true;
        Object invalid = addRow(1, null);
        addValidRow();

        loadCache();

        assertValidRowLoaded();
        assertEquals(List.of(invalid), deleted);
        assertEquals(1, logs.size());
        LogRecord failure = logs.get(0);
        assertEquals(Level.SEVERE, failure.getLevel());
        assertTrue(failure.getMessage().contains(tableName()));
        assertTrue(failure.getMessage().contains("ID 1"));
        assertTrue(failure.getMessage().contains("retained"));
        assertEquals("database unavailable", failure.getThrown().getMessage());
    }

    @Test
    public void everyInvalidCoordinateShapeIsExcludedBeforeScheduling() throws Exception {
        List<Location> invalidLocations = Arrays.asList(
                null,
                new Location(null, 1, 70, 1),
                new Location(world, Double.NaN, 70, 1),
                new Location(world, 1, Double.POSITIVE_INFINITY, 1),
                new Location(world, 1, 70, Double.NEGATIVE_INFINITY),
                new Location(world, (double) Integer.MAX_VALUE + 1, 70, 1),
                new Location(world, 1, 70, (double) Integer.MIN_VALUE - 1),
                new Location(world, 1, -65, 1),
                new Location(world, 1, 320, 1));
        for (int index = 0; index < invalidLocations.size(); index++) {
            addRow(index + 1, invalidLocations.get(index));
        }
        addValidRow();

        loadCache();

        assertValidRowLoaded();
        assertTrue(deleted.isEmpty());
        assertEquals(invalidLocations.size(), logs.size());
        for (int index = 0; index < logs.size(); index++) {
            assertTrue(logs.get(index).getMessage().contains("ID " + (index + 1) + ":"));
        }
    }

    private Object repositoryCall(Object instance, Method method, Object[] args) {
        return switch (method.getName()) {
            case "findAll", "loadByWorldName" -> rows;
            case "delete" -> {
                deleted.add(args[0]);
                if (failDelete) {
                    throw new IllegalStateException("database unavailable");
                }
                yield null;
            }
            default -> defaultValue(method.getReturnType());
        };
    }

    private Object addRow(int id, Location location) {
        Object row;
        if (kind == Kind.BLOCK) {
            BlockStackData data = new BlockStackData();
            data.setId(BigInteger.valueOf(id));
            data.setMaterial("STONE");
            data.setLocation(location);
            row = data;
        } else {
            SpawnerStackData data = new SpawnerStackData();
            data.setId(BigInteger.valueOf(id));
            data.setLocation(location);
            row = data;
        }
        rows.add(row);
        return row;
    }

    private void addValidRow() {
        addRow(100, new Location(world, 1.9, 70.8, -1.1));
    }

    private void cleanupAction(CleanupAction action) throws Exception {
        field(config.getClass(), "cleanupAction").set(config, action);
    }

    private void loadCache() {
        if (kind == Kind.BLOCK) {
            ((StackedBlockManagerImpl) manager).loadCache();
        } else {
            ((StackedSpawnerManagerImpl) manager).loadLoadedWorlds();
        }
    }

    private void assertValidRowLoaded() throws Exception {
        Map<?, ?> cache = (Map<?, ?>) field(manager.getClass(), kind == Kind.BLOCK ? "stackedBlocks" : "spawnerCache").get(manager);
        assertEquals(1, cache.size());
        Location expected = new Location(world, 1, 70, -2);
        assertTrue(cache.containsKey(expected));
        Object stack = cache.get(expected);
        Location actual = kind == Kind.BLOCK ? ((StackedBlockImpl) stack).getLocation() : ((StackedSpawnerImpl) stack).getLocation();
        assertEquals(expected, actual);
    }

    private String tableName() {
        return kind == Kind.BLOCK ? "stacked_blocks" : "stacked_spawners";
    }

    private static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (instance, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> instance == args[0];
                    case "hashCode" -> System.identityHashCode(instance);
                    case "toString" -> type.getSimpleName();
                    default -> null;
                };
            }
            return handler.invoke(instance, method, args);
        }));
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
        if (type == double.class) {
            return 0.0;
        }
        if (type == float.class) {
            return 0.0F;
        }
        return 0;
    }
}
