package com.songoda.ultimatestacker.stack.entity;

import com.songoda.core.SongodaPlugin;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.event.entity.MobStackEvent;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.config.MobsConfig;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.BoundingBox;
import org.junit.After;
import org.junit.Before;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Logger;

import static com.songoda.ultimatestacker.fixture.UnwiredFixture.createUnwiredFixture;

public class MobStackTestSupport {

    protected final MobConfig config = createUnwiredFixture(MobConfig.class);
    protected final MobsConfig mobsConfig = createUnwiredFixture(MobsConfig.class);
    protected final StackedEntityManagerImpl manager = createUnwiredFixture(StackedEntityManagerImpl.class);
    protected final List<Mob> mobs = new ArrayList<>();
    protected Consumer<MobStackEvent> onMerge = event -> { };
    protected boolean primaryThread = true;
    protected int mergeEvents;
    protected long worldTime = 100L;
    protected int nearbyQueries;
    protected int chunkEntityReads;
    protected World world;
    private Object previousServer;
    private Object previousPlugin;

    @Before
    public void installMobServer() throws Exception {
        Field server = Bukkit.class.getDeclaredField("server");
        server.setAccessible(true);
        previousServer = server.get(null);
        PluginManager plugins = proxy(PluginManager.class, (instance, method, args) -> switch (method.getName()) {
            case "callEvent" -> {
                if (args[0] instanceof MobStackEvent event) {
                    mergeEvents++;
                    onMerge.accept(event);
                }
                yield null;
            }
            case "isPluginEnabled" -> false;
            case "getPlugin" -> null;
            default -> defaultValue(method.getReturnType());
        });
        server.set(null, proxy(Server.class, (instance, method, args) -> switch (method.getName()) {
            case "isPrimaryThread" -> primaryThread;
            case "getPluginManager" -> plugins;
            case "getBukkitVersion", "getVersion" -> "1.18.2-R0.1-SNAPSHOT";
            case "getMinecraftVersion" -> "1.18.2";
            case "getLogger" -> Logger.getLogger("MobStackTest");
            default -> defaultValue(method.getReturnType());
        }));
        Field plugin = SongodaPlugin.class.getDeclaredField("instance");
        plugin.setAccessible(true);
        previousPlugin = plugin.get(null);
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        UltimateStacker testPlugin = (UltimateStacker) ((Unsafe) unsafeField.get(null)).allocateInstance(UltimateStacker.class);
        set(JavaPlugin.class, testPlugin, "description", new PluginDescriptionFile("UltimateStacker", "test", UltimateStacker.class.getName()));
        plugin.set(null, testPlugin);

        world = proxy(World.class, (instance, method, args) -> switch (method.getName()) {
            case "getName" -> "world";
            case "getFullTime" -> worldTime;
            case "isChunkLoaded" -> true;
            case "getChunkAt" -> chunk();
            case "getNearbyEntities" -> mobs.stream().filter(candidate -> candidate.valid).map(candidate -> (Entity) candidate.entity).toList();
            case "spawnEntity" -> mob((EntityType) args[1], 1).entity;
            case "spawn" -> {
                Class<?> entityClass = (Class<?>) args[1];
                EntityType type = Arrays.stream(EntityType.values())
                        .filter(candidate -> candidate.getEntityClass() == entityClass).findFirst().orElseThrow();
                yield mob(type, 1).entity;
            }
            default -> defaultValue(method.getReturnType());
        });
        set(MobConfig.class, config, "displayStackInName", false);
        set(MobConfig.class, config, "activeChecks", List.of());
        set(StackedEntityManagerImpl.class, manager, "mobConfig", config);
        set(StackedEntityManagerImpl.class, manager, "mobsConfig", mobsConfig);
        set(StackedEntityManagerImpl.class, manager, "spawnerConfig", createUnwiredFixture(SpawnerConfig.class));
    }

    @After
    public void restoreMobServer() throws Exception {
        set(Bukkit.class, null, "server", previousServer);
        set(SongodaPlugin.class, null, "instance", previousPlugin);
    }

    protected Mob mob(EntityType type, int amount) {
        return mob(type, BigInteger.valueOf(amount));
    }

    protected Mob mob(EntityType type, BigInteger amount) {
        Mob mob = new Mob(type, amount);
        mobs.add(mob);
        return mob;
    }

    protected Chunk chunk() {
        return proxy(Chunk.class, (instance, method, args) -> switch (method.getName()) {
            case "getEntities" -> {
                chunkEntityReads++;
                yield mobs.stream().filter(mob -> mob.valid).map(mob -> mob.entity).toArray(Entity[]::new);
            }
            case "getWorld" -> world;
            case "getX", "getZ" -> 0;
            default -> defaultValue(method.getReturnType());
        });
    }

    protected static void set(Class<?> owner, Object target, String name, Object value) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    protected static <T> T proxy(Class<T> type, InvocationHandler handler) {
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

    protected class Mob {

        public final UUID id = UUID.randomUUID();
        public final Map<NamespacedKey, Object> data = new HashMap<>();
        public final Map<String, Object> traits = new HashMap<>();
        public final LivingEntity entity;
        public Location location = new Location(world, 8, 64, 8);
        public Component name;
        public boolean valid = true;
        public boolean onGround = true;
        public boolean swimming;
        public int ticks = 20;
        public int amountWrites;

        private Mob(EntityType type, BigInteger amount) {
            if (amount != null) {
                data.put(Keys.STACK_AMOUNT, amount.toString());
            }
            PersistentDataContainer pdc = proxy(PersistentDataContainer.class, (instance, method, args) -> switch (method.getName()) {
                case "get" -> data.get(args[0]);
                case "has" -> data.containsKey(args[0]);
                case "getKeys" -> data.keySet();
                case "set" -> {
                    if (Keys.STACK_AMOUNT.equals(args[0])) {
                        amountWrites++;
                    }
                    yield data.put((NamespacedKey) args[0], args[2]);
                }
                case "remove" -> data.remove(args[0]);
                case "isEmpty" -> data.isEmpty();
                default -> defaultValue(method.getReturnType());
            });
            Class<? extends Entity> typeClass = type.getEntityClass();
            entity = (LivingEntity) proxy(typeClass, (instance, method, args) -> {
                if (traits.containsKey(method.getName())) {
                    return traits.get(method.getName());
                }
                return switch (method.getName()) {
                    case "getUniqueId" -> id;
                    case "getType" -> type;
                    case "getWorld" -> world;
                    case "getLocation" -> location.clone();
                    case "getNearbyEntities" -> {
                        nearbyQueries++;
                        double radius = (double) args[0];
                        yield mobs.stream().filter(other -> other != this && other.valid
                                && other.location.distanceSquared(location) <= radius * radius)
                                .map(other -> (Entity) other.entity).toList();
                    }
                    case "getBoundingBox" -> BoundingBox.of(location, 0.3, 0.9, 0.3);
                    case "getChunk" -> chunk();
                    case "getPersistentDataContainer" -> pdc;
                    case "isValid" -> valid;
                    case "isDead" -> !valid;
                    case "getHealth" -> 20.0;
                    case "isOnGround" -> onGround;
                    case "isSwimming" -> swimming;
                    case "getTicksLived" -> ticks;
                    case "isAdult" -> true;
                    case "hasAI" -> true;
                    case "setAI" -> {
                        traits.put("hasAI", args[0]);
                        yield null;
                    }
                    case "setBaby" -> {
                        traits.put("isBaby", args[0]);
                        yield null;
                    }
                    case "customName" -> {
                        if (args == null || args.length == 0) {
                            yield name;
                        }
                        name = (Component) args[0];
                        yield null;
                    }
                    case "remove" -> {
                        valid = false;
                        yield null;
                    }
                    default -> defaultValue(method.getReturnType());
                };
            });
        }

        public BigInteger amount() {
            return new BigInteger((String) data.getOrDefault(Keys.STACK_AMOUNT, "1"));
        }
    }
}
