package com.songoda.ultimatestacker.stack.block;

import com.songoda.core.SongodaPlugin;
import com.songoda.core.text.hologram.Hologram;
import com.songoda.core.text.hologram.HologramManager;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.config.BlockConfig;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.songoda.ultimatestacker.fixture.UnwiredFixture.createUnwiredFixture;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

public class StackedBlockHologramTest {

    private Object previousServer;
    private Object previousPlugin;
    private World world;
    private Component renderedName;
    private int nameUpdates;

    @Before
    public void installServer() throws Exception {
        previousServer = field(Bukkit.class, "server").get(null);
        previousPlugin = field(SongodaPlugin.class, "instance").get(null);
        field(Bukkit.class, "server").set(null, proxy(Server.class, (instance, method, args) -> switch (method.getName()) {
            case "isPrimaryThread" -> true;
            case "getBukkitVersion", "getVersion" -> "1.18.2-R0.1-SNAPSHOT";
            case "getMinecraftVersion" -> "1.18.2";
            case "getOnlinePlayers" -> List.of();
            default -> defaultValue(method.getReturnType());
        }));
        Unsafe unsafe = (Unsafe) field(Unsafe.class, "theUnsafe").get(null);
        UltimateStacker plugin = (UltimateStacker) unsafe.allocateInstance(UltimateStacker.class);
        field(JavaPlugin.class, "description").set(plugin, new PluginDescriptionFile("UltimateStacker", "test", UltimateStacker.class.getName()));
        field(SongodaPlugin.class, "instance").set(null, plugin);

        PersistentDataContainer data = proxy(PersistentDataContainer.class, (instance, method, args) -> defaultValue(method.getReturnType()));
        ArmorStand stand = proxy(ArmorStand.class, (instance, method, args) -> switch (method.getName()) {
            case "getPersistentDataContainer" -> data;
            case "customName" -> {
                if (args != null && args.length == 1) {
                    renderedName = (Component) args[0];
                    nameUpdates++;
                }
                yield args == null || args.length == 0 ? renderedName : null;
            }
            case "teleportAsync" -> CompletableFuture.completedFuture(true);
            default -> defaultValue(method.getReturnType());
        });
        UUID worldId = UUID.randomUUID();
        world = proxy(World.class, (instance, method, args) -> switch (method.getName()) {
            case "getUID" -> worldId;
            case "getName" -> "hologram-test";
            case "getMinHeight" -> -64;
            case "getMaxHeight" -> 320;
            case "isChunkLoaded" -> true;
            case "spawn" -> stand;
            default -> defaultValue(method.getReturnType());
        });
    }

    @After
    public void restoreServer() throws Exception {
        Hologram hologram = HologramManager.getHologram("block_" + world.getUID() + "_8_64_8");
        if (hologram != null) {
            HologramManager.removeHologram(hologram);
        }
        field(SongodaPlugin.class, "instance").set(null, previousPlugin);
        field(Bukkit.class, "server").set(null, previousServer);
    }

    @Test
    public void firstStackRendersAfterSpawnAndLaterMergesRefreshItsAmount() throws Exception {
        BlockConfig config = createUnwiredFixture(BlockConfig.class);
        field(BlockConfig.class, "hologramFormat").set(config, List.of("<block-name> x<amount>"));
        Location location = new Location(world, 8, 64, 8);
        StackedBlockImpl stack = new StackedBlockImpl(location, "IRON_BLOCK", BigInteger.TWO);
        Map<Location, StackedBlockImpl> stacks = Map.of(location, stack);

        Hologram hologram = StackedBlockHologramHandler.createHologram(stack, config, stacks);

        assertSame(hologram, stack.getHologram());
        assertEquals(Component.text("Iron Block x2"), renderedName);
        assertEquals("Creation must refresh the name after the initial spawn configuration", 2, nameUpdates);
        assertEquals(1, hologram.getArmorStands().size());

        stack.addAmount(BigInteger.ONE);
        StackedBlockHologramHandler.updateHologram(stack, config, stacks);

        assertEquals(Component.text("Iron Block x3"), renderedName);
        assertEquals(3, nameUpdates);
        assertEquals(1, hologram.getArmorStands().size());
    }

    private static Field field(Class<?> type, String name) throws ReflectiveOperationException {
        Field field = type.getDeclaredField(name);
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
        if (type == double.class) {
            return 0.0;
        }
        if (type == float.class) {
            return 0.0F;
        }
        if (type == long.class) {
            return 0L;
        }
        return 0;
    }
}
