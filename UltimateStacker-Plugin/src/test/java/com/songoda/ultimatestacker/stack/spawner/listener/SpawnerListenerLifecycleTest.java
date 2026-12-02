package com.songoda.ultimatestacker.stack.spawner.listener;

import com.songoda.ultimatestacker.api.modules.stack.spawner.StackedSpawner;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import com.songoda.ultimatestacker.stack.spawner.handler.SpawnerItemHandler;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerManagerImpl;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import static com.songoda.ultimatestacker.fixture.UnwiredFixture.createUnwiredFixture;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class SpawnerListenerLifecycleTest {

    private final List<Runnable> scheduledTasks = new ArrayList<>();
    private final RecordingSpawnerManager manager = new RecordingSpawnerManager();
    private Field serverField;
    private Object previousServer;
    private boolean primaryThread = true;

    @Before
    public void installServer() throws ReflectiveOperationException {
        BukkitTask task = inaccessible(BukkitTask.class);
        BukkitScheduler scheduler = proxy(BukkitScheduler.class, (instance, method, arguments) -> {
            if (method.getName().equals("runTaskLater")) {
                assertEquals(1L, arguments[2]);
                scheduledTasks.add((Runnable) arguments[1]);
                return task;
            }
            throw new AssertionError("Unexpected scheduler access: " + method.getName());
        });
        serverField = Bukkit.class.getDeclaredField("server");
        serverField.setAccessible(true);
        previousServer = serverField.get(null);
        serverField.set(null, proxy(Server.class, (instance, method, arguments) -> switch (method.getName()) {
            case "isPrimaryThread" -> primaryThread;
            case "getScheduler" -> scheduler;
            default -> throw new AssertionError("Unexpected server access: " + method.getName());
        }));
    }

    @After
    public void restoreServer() throws IllegalAccessException {
        serverField.set(null, previousServer);
    }

    @Test
    public void placementCleanupReadsCancellationAfterOtherListenersHaveRun() throws ReflectiveOperationException {
        BlockPlaceEvent event = placementEvent();
        StackedSpawner spawner = placedSpawner();

        schedulePlacementCleanup(listener(createUnwiredFixture(SpawnerConfig.class)), event, spawner);

        assertNull(manager.deletedSpawner);
        event.setCancelled(true);
        runScheduledTask();
        assertSame(spawner, manager.deletedSpawner);
    }

    @Test
    public void successfulPlacementKeepsItsSpawnerRecord() throws ReflectiveOperationException {
        schedulePlacementCleanup(listener(createUnwiredFixture(SpawnerConfig.class)), placementEvent(), placedSpawner());

        runScheduledTask();

        assertNull(manager.deletedSpawner);
    }

    @Test
    public void placementThatIsUncancelledBeforeCompletionKeepsItsSpawnerRecord() throws ReflectiveOperationException {
        BlockPlaceEvent event = placementEvent();
        event.setCancelled(true);
        schedulePlacementCleanup(listener(createUnwiredFixture(SpawnerConfig.class)), event, placedSpawner());

        event.setCancelled(false);
        runScheduledTask();

        assertNull(manager.deletedSpawner);
    }

    @Test
    public void explosionProtectsForeignBlocksWithoutReadingTheirData() throws ReflectiveOperationException {
        primaryThread = false;
        Block foreignBlock = inaccessible(Block.class);
        EntityExplodeEvent event = explosionEvent(foreignBlock);

        listener(createUnwiredFixture(SpawnerConfig.class)).onSpawnerExplosion(event);

        assertTrue(event.blockList().isEmpty());
        assertTrue(scheduledTasks.isEmpty());
    }

    @Test
    public void explosionProtectionDoesNotReadForeignBlockType() throws ReflectiveOperationException {
        primaryThread = false;
        SpawnerConfig config = createUnwiredFixture(SpawnerConfig.class);
        setField(config, "preventSpawnersFromExploding", true);
        EntityExplodeEvent event = explosionEvent(inaccessible(Block.class));

        listener(config).onSpawnerExplosion(event);

        assertTrue(event.blockList().isEmpty());
        assertTrue(scheduledTasks.isEmpty());
    }

    @Test
    public void explosionProtectionKeepsOwnedSpawnersWithoutReadingTheirState() throws ReflectiveOperationException {
        SpawnerConfig config = createUnwiredFixture(SpawnerConfig.class);
        setField(config, "preventSpawnersFromExploding", true);
        Location location = location();
        Block block = proxy(Block.class, (instance, method, arguments) -> switch (method.getName()) {
            case "getType" -> Material.SPAWNER;
            case "getLocation" -> location;
            default -> throw new AssertionError("Unexpected protected block access: " + method.getName());
        });
        EntityExplodeEvent event = explosionEvent(block);

        listener(config).onSpawnerExplosion(event);

        assertTrue(event.blockList().isEmpty());
        assertTrue(scheduledTasks.isEmpty());
    }

    @Test
    public void ownedExplosionDropsTheTypeReadFromTheCreatureSpawner() throws ReflectiveOperationException {
        CreatureSpawner state = proxy(CreatureSpawner.class, (instance, method, arguments) -> {
            if (method.getName().equals("getSpawnedType")) {
                return EntityType.BLAZE;
            }
            throw new AssertionError("Unexpected spawner state access: " + method.getName());
        });
        Block destroyedBlock = proxy(Block.class, (instance, method, arguments) -> {
            if (method.getName().equals("getType")) {
                return Material.AIR;
            }
            throw new AssertionError("Unexpected destroyed block access: " + method.getName());
        });
        World world = proxy(World.class, (instance, method, arguments) -> switch (method.getName()) {
            case "isChunkLoaded" -> true;
            case "getBlockAt" -> destroyedBlock;
            case "dropItemNaturally" -> null;
            default -> throw new AssertionError("Unexpected world access: " + method.getName());
        });
        Location location = new Location(world, 8, 64, 8);
        Block block = proxy(Block.class, (instance, method, arguments) -> switch (method.getName()) {
            case "getType" -> Material.SPAWNER;
            case "getLocation" -> location;
            case "getState" -> state;
            default -> throw new AssertionError("Unexpected exploding block access: " + method.getName());
        });
        List<EntityType> droppedTypes = new ArrayList<>();
        SpawnerListener listener = listener(createUnwiredFixture(SpawnerConfig.class));
        setField(listener, "spawnerItemHandler", new SpawnerItemHandler() {
            @Override
            public ItemStack createSpawnerItem(EntityType type, BigInteger amount) {
                droppedTypes.add(type);
                assertEquals(BigInteger.ONE, amount);
                return new ItemStack(Material.SPAWNER);
            }
        });

        listener.onSpawnerExplosion(explosionEvent(block));
        assertTrue(droppedTypes.isEmpty());
        runScheduledTask();

        assertEquals(List.of(EntityType.BLAZE), droppedTypes);
    }

    private SpawnerListener listener(SpawnerConfig config) throws ReflectiveOperationException {
        SpawnerListener listener = new SpawnerListener();
        setField(listener, "spawnerConfig", config);
        setField(listener, "spawnerService", manager);
        setField(listener, "stackedSpawnerManagerImpl", manager);
        return listener;
    }

    private void schedulePlacementCleanup(SpawnerListener listener, BlockPlaceEvent event, StackedSpawner spawner) throws ReflectiveOperationException {
        Method method = SpawnerListener.class.getDeclaredMethod("scheduleCancelledPlacementCleanup", BlockPlaceEvent.class, StackedSpawner.class);
        method.setAccessible(true);
        method.invoke(listener, event, spawner);
    }

    private void runScheduledTask() {
        assertEquals(1, scheduledTasks.size());
        scheduledTasks.remove(0).run();
    }

    private BlockPlaceEvent placementEvent() {
        return new BlockPlaceEvent(inaccessible(Block.class), null, null, null, null, true, EquipmentSlot.HAND);
    }

    private StackedSpawner placedSpawner() {
        Location location = location();
        return proxy(StackedSpawner.class, (instance, method, arguments) -> {
            if (method.getName().equals("getLocation")) {
                return location;
            }
            throw new AssertionError("Unexpected stacked spawner access: " + method.getName());
        });
    }

    private EntityExplodeEvent explosionEvent(Block block) {
        return new EntityExplodeEvent(inaccessible(Entity.class), location(), new ArrayList<>(List.of(block)), 0.0F);
    }

    private Location location() {
        return new Location(inaccessible(World.class), 8, 64, 8);
    }

    private void setField(Object target, String name, Object value) throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private <T> T inaccessible(Class<T> type) {
        return proxy(type, (instance, method, arguments) -> {
            throw new AssertionError("Unexpected " + type.getSimpleName() + " access: " + method.getName());
        });
    }

    private <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (instance, method, arguments) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> instance == arguments[0];
                    case "hashCode" -> System.identityHashCode(instance);
                    case "toString" -> type.getSimpleName();
                    default -> throw new AssertionError("Unexpected object access: " + method.getName());
                };
            }
            return handler.invoke(instance, method, arguments);
        }));
    }

    private static class RecordingSpawnerManager extends StackedSpawnerManagerImpl {

        private StackedSpawner deletedSpawner;

        @Override
        public StackedSpawner getStackedSpawner(Location location) {
            return null;
        }

        @Override
        public void deleteStackedSpawnerWithRetry(StackedSpawner spawner) {
            deletedSpawner = spawner;
        }
    }
}
