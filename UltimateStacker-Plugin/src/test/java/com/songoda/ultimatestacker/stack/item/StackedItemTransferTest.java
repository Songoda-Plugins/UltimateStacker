package com.songoda.ultimatestacker.stack.item;

import com.songoda.core.SongodaPlugin;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItem;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemDestination;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemTransferResult;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemTransferResult.Status;
import com.songoda.ultimatestacker.config.ItemConfig;
import com.songoda.ultimatestacker.config.ItemsConfig;
import com.songoda.ultimatestacker.stack.item.listener.ItemStackListener;
import net.vortexdevelopment.vinject.annotation.component.Root;
import net.vortexdevelopment.vinject.di.DependencyContainer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginLogger;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToIntFunction;
import java.util.logging.Logger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class StackedItemTransferTest {

    private Object previousServer;
    private Object previousPlugin;
    private Object previousContainer;
    private DependencyContainer container;
    private StackedItemManagerImpl manager;
    private ItemNameFormatter formatter;
    private World world;
    private boolean primaryThread = true;

    @Root(packageName = "com.songoda.ultimatestacker.transferfixture", createInstance = false)
    public static class TransferTestRoot {
    }

    @Before
    public void installServerAndContainer() throws Exception {
        previousServer = field(Bukkit.class, "server").get(null);
        previousPlugin = field(SongodaPlugin.class, "instance").get(null);
        previousContainer = field(DependencyContainer.class, "instance").get(null);
        field(Bukkit.class, "server").set(null, proxy(Server.class, (instance, method, args) -> switch (method.getName()) {
            case "isPrimaryThread" -> primaryThread;
            case "getBukkitVersion", "getVersion" -> "1.18.2-R0.1-SNAPSHOT";
            case "getMinecraftVersion" -> "1.18.2";
            case "getLogger" -> Logger.getLogger("StackedItemTransferTest");
            default -> defaultValue(method.getReturnType());
        }));
        Unsafe unsafe = (Unsafe) field(Unsafe.class, "theUnsafe").get(null);
        UltimateStacker plugin = (UltimateStacker) unsafe.allocateInstance(UltimateStacker.class);
        field(JavaPlugin.class, "description").set(plugin, new PluginDescriptionFile("UltimateStacker", "test", UltimateStacker.class.getName()));
        field(JavaPlugin.class, "server").set(plugin, Bukkit.getServer());
        field(JavaPlugin.class, "logger").set(plugin, new PluginLogger(plugin));
        field(SongodaPlugin.class, "instance").set(null, plugin);
        world = proxy(World.class, (instance, method, args) -> switch (method.getName()) {
            case "getName" -> "transfer-test";
            case "getUID" -> new UUID(0, 1);
            default -> defaultValue(method.getReturnType());
        });
        container = new DependencyContainer(TransferTestRoot.class.getAnnotation(Root.class), TransferTestRoot.class, null, null, null, null);
        ItemConfig config = container.newInstance(ItemConfig.class);
        field(ItemConfig.class, "hologramsEnabled").set(config, false);
        container.newInstance(ItemsConfig.class);
        container.newInstance(ItemNameFormatter.class);
        container.newInstance(StackedItemManagerImpl.class);
        manager = container.getDependency(StackedItemManagerImpl.class);
        formatter = container.getDependency(ItemNameFormatter.class);
    }

    @After
    public void restoreGlobals() throws Exception {
        field(DependencyContainer.class, "instance").set(null, previousContainer);
        field(SongodaPlugin.class, "instance").set(null, previousPlugin);
        field(Bukkit.class, "server").set(null, previousServer);
    }

    @Test
    public void partiallyFilledInventoryLeavesExactRemainderAcrossRepeatedPickups() {
        GroundItem ground = new GroundItem(BigInteger.valueOf(500), 64);
        ReceivingInventory inventory = new ReceivingInventory(100);

        assertResult(manager.transferTo(inventory.inventory, ground.stack()), 100, 400, Status.PARTIAL);
        assertEquals(100, inventory.accepted);
        assertEquals("400", ground.data.get(Keys.STACK_AMOUNT));
        assertResult(manager.transferTo(inventory.inventory, ground.stack()), 0, 400, Status.NO_SPACE);

        inventory.capacity = 1000;
        assertResult(manager.transferTo(inventory.inventory, ground.stack()), 400, 0, Status.COMPLETE);
        assertFalse(ground.valid);
        assertEquals(500, inventory.accepted);
        assertResult(manager.transferTo(inventory.inventory, ground.stack()), 0, 0, Status.REJECTED);
        assertEquals(500, inventory.accepted);
    }

    @Test
    public void staleWrappersCannotRestoreAlreadyTransferredAmounts() {
        GroundItem ground = new GroundItem(BigInteger.valueOf(500), 64);
        StackedItem oldView = ground.stack();
        manager.transferTo(destination(offered -> Math.min(36, offered.getAmount())), ground.stack());

        assertEquals(BigInteger.valueOf(464), oldView.getAmount());
        oldView.removeAmount(BigInteger.valueOf(4));
        assertEquals(BigInteger.valueOf(460), ground.stack().getAmount());
        oldView.addAmount(BigInteger.TEN);
        assertEquals(BigInteger.valueOf(470), ground.stack().getAmount());
    }

    @Test
    public void batchesRespectNormalStackSizesAndPreserveItemIdentity() {
        for (int maximum : new int[]{1, 16, 64}) {
            GroundItem ground = new GroundItem(BigInteger.valueOf(maximum * 2L + 1), maximum);
            List<Integer> batches = new ArrayList<>();
            StackedItemTransferResult result = manager.transferTo(destination(offered -> {
                assertTrue(offered instanceof TaggedItemStack);
                assertEquals("custom:enchanted-item", ((TaggedItemStack) offered).identity);
                assertNotSame(ground.representation, offered);
                assertTrue(offered.getAmount() <= maximum);
                batches.add(offered.getAmount());
                return offered.getAmount();
            }), ground.stack());

            assertEquals(Status.COMPLETE, result.status());
            assertEquals(List.of(maximum, maximum, 1), batches);
        }
    }

    @Test
    public void largeAmountIsNotTruncatedToInteger() {
        BigInteger amount = BigInteger.ONE.shiftLeft(80);
        GroundItem ground = new GroundItem(amount, 64);
        StackedItemTransferResult result = manager.transferTo(destination(offered -> 1), ground.stack());

        assertEquals(BigInteger.ONE, result.transferred());
        assertEquals(amount.subtract(BigInteger.ONE), result.remaining());
        assertEquals(result.remaining(), ground.stack().getAmount());
    }

    @Test
    public void inventoryCompatibilityUsesOriginalItemIdentity() {
        GroundItem ground = new GroundItem(BigInteger.TEN, 64);
        ReceivingInventory inventory = new ReceivingInventory(64);
        inventory.compatibleItem = new TaggedItemStack(64, "custom:different-enchantments");

        assertResult(manager.transferTo(inventory.inventory, ground.stack()), 0, 10, Status.NO_SPACE);
        assertEquals(0, inventory.accepted);
        inventory.compatibleItem = ground.representation.clone();
        assertResult(manager.transferTo(inventory.inventory, ground.stack()), 10, 0, Status.COMPLETE);
        assertEquals(10, inventory.accepted);
    }

    @Test
    public void adapterExceptionKeepsEarlierCommittedBatchesAndReleasesGuard() {
        GroundItem ground = new GroundItem(BigInteger.valueOf(150), 64);
        int[] calls = {0};
        StackedItemTransferResult result = manager.transferTo(destination(offered -> {
            if (++calls[0] == 2) {
                throw new IllegalStateException("Storage rejected this batch without mutation");
            }
            return offered.getAmount();
        }), ground.stack());

        assertResult(result, 64, 86, Status.DESTINATION_ERROR);
        assertEquals(BigInteger.valueOf(86), ground.stack().getAmount());
        assertResult(manager.transferTo(destination(ItemStack::getAmount), ground.stack()), 86, 0, Status.COMPLETE);
    }

    @Test
    public void invalidAdapterCountsStopWithoutRetrying() {
        for (int invalid : new int[]{-1, 65}) {
            GroundItem ground = new GroundItem(BigInteger.valueOf(100), 64);
            int[] calls = {0};
            StackedItemTransferResult result = manager.transferTo(destination(offered -> {
                calls[0]++;
                return invalid;
            }), ground.stack());

            assertEquals(Status.DESTINATION_ERROR, result.status());
            assertEquals(BigInteger.ZERO, result.transferred());
            assertEquals(1, calls[0]);
            assertEquals(Status.REJECTED, manager.transferTo(destination(offered -> {
                throw new AssertionError("Uncertain source must never be retried");
            }), ground.stack()).status());
        }
    }

    @Test
    public void failedInventoryRollbackQuarantinesSourceInsteadOfRetrying() {
        GroundItem ground = new GroundItem(BigInteger.valueOf(100), 64);
        ReceivingInventory inventory = new ReceivingInventory(100);
        inventory.failInsertAfterAcceptance = true;
        inventory.failRollback = true;

        assertEquals(Status.DESTINATION_ERROR, manager.transferTo(inventory.inventory, ground.stack()).status());
        assertEquals(64, inventory.accepted);
        assertEquals(Status.REJECTED, manager.transferTo(inventory.inventory, ground.stack()).status());
        assertEquals(64, inventory.accepted);
        assertThrows(IllegalStateException.class, () -> ground.stack().addAmount(BigInteger.ONE));
    }

    @Test
    public void sourcePersistenceFailureAfterInsertionCannotRetryAcceptedBatch() {
        GroundItem ground = new GroundItem(BigInteger.valueOf(100), 64);
        StackedItem view = ground.stack();
        ground.failAmountWrites = true;
        int[] accepted = {0};
        StackedItemDestination destination = destination(offered -> {
            accepted[0] += offered.getAmount();
            return offered.getAmount();
        });

        assertEquals(Status.DESTINATION_ERROR, manager.transferTo(destination, view).status());
        assertEquals(64, accepted[0]);
        assertEquals(Status.REJECTED, manager.transferTo(destination, view).status());
        assertEquals(64, accepted[0]);
        assertThrows(IllegalStateException.class, () -> view.setAmount(BigInteger.valueOf(100)));
    }

    @Test
    public void callbacksCannotRecursivelyTransferOrMutateTheSource() {
        GroundItem ground = new GroundItem(BigInteger.valueOf(10), 64);
        StackedItem view = ground.stack();
        StackedItemTransferResult result = manager.transferTo(destination(offered -> {
            assertEquals(Status.REJECTED, manager.transferTo(destination(ItemStack::getAmount), view).status());
            assertThrows(IllegalStateException.class, () -> view.addAmount(BigInteger.ONE));
            assertThrows(IllegalStateException.class, () -> view.setAmount(BigInteger.valueOf(100)));
            assertThrows(IllegalStateException.class, view::takeOne);
            return offered.getAmount();
        }), view);

        assertResult(result, 10, 0, Status.COMPLETE);
        assertThrows(IllegalStateException.class, () -> view.setAmount(BigInteger.TEN));
    }

    @Test
    public void unsafeDestinationAndForeignSourceCauseNoInsertion() {
        GroundItem ground = new GroundItem(BigInteger.valueOf(10), 64);
        StackedItem view = ground.stack();
        StackedItemDestination unsafe = new StackedItemDestination() {
            @Override
            public boolean isSafeOnCurrentThread() {
                return false;
            }

            @Override
            public int insert(ItemStack offered) {
                throw new AssertionError("Unsafe inventory was accessed");
            }
        };
        assertEquals(Status.REJECTED, manager.transferTo(unsafe, view).status());
        primaryThread = false;
        assertEquals(Status.REJECTED, manager.transferTo(destination(offered -> {
            throw new AssertionError("Foreign source was transferred");
        }), view).status());
        primaryThread = true;
        assertEquals(BigInteger.TEN, view.getAmount());
    }

    @Test
    public void formattingFailureCannotRestoreAcceptedItems() {
        GroundItem ground = new GroundItem(BigInteger.valueOf(100), 64);
        ground.failNameUpdates = true;

        assertResult(manager.transferTo(destination(offered -> 10), ground.stack()), 10, 90, Status.PARTIAL);
        assertEquals("90", ground.data.get(Keys.STACK_AMOUNT));
        ground.failNameUpdates = false;
        assertResult(manager.transferTo(destination(ItemStack::getAmount), ground.stack()), 90, 0, Status.COMPLETE);
    }

    @Test
    public void hopperAndPlayerEventsCancelVanillaBeforeInsertion() {
        ItemStackListener listener = container.newInstance(ItemStackListener.class);
        GroundItem hopperItem = new GroundItem(BigInteger.TEN, 64);
        ReceivingInventory hopper = new ReceivingInventory(100);
        InventoryPickupItemEvent hopperEvent = new InventoryPickupItemEvent(hopper.inventory, hopperItem.item);
        hopper.beforeInsert = () -> assertTrue(hopperEvent.isCancelled());

        listener.onHopperPickup(hopperEvent);
        assertEquals(10, hopper.accepted);

        GroundItem playerItem = new GroundItem(BigInteger.TEN, 64);
        ReceivingInventory playerInventory = new ReceivingInventory(100);
        Player player = proxy(Player.class, (instance, method, args) -> switch (method.getName()) {
            case "getInventory" -> playerInventory.inventory;
            default -> defaultValue(method.getReturnType());
        });
        EntityPickupItemEvent playerEvent = new EntityPickupItemEvent(player, playerItem.item, 0);
        playerInventory.beforeInsert = () -> assertTrue(playerEvent.isCancelled());

        listener.onItemPickup(playerEvent);
        assertEquals(10, playerInventory.accepted);
    }

    @Test
    public void alreadyCancelledEventsNeverInsert() {
        ItemStackListener listener = container.newInstance(ItemStackListener.class);
        GroundItem ground = new GroundItem(BigInteger.TEN, 64);
        ReceivingInventory inventory = new ReceivingInventory(100);
        InventoryPickupItemEvent event = new InventoryPickupItemEvent(inventory.inventory, ground.item);
        event.setCancelled(true);

        listener.onHopperPickup(event);

        assertEquals(0, inventory.accepted);
        assertEquals(BigInteger.TEN, ground.stack().getAmount());
    }

    @Test
    public void cancelledPlayerPickupAndOrdinaryHopperItemsStayUntouched() {
        ItemStackListener listener = container.newInstance(ItemStackListener.class);
        GroundItem ground = new GroundItem(BigInteger.TEN, 64);
        ReceivingInventory inventory = new ReceivingInventory(100);
        Player player = proxy(Player.class, (instance, method, args) -> switch (method.getName()) {
            case "getInventory" -> inventory.inventory;
            default -> defaultValue(method.getReturnType());
        });
        EntityPickupItemEvent playerEvent = new EntityPickupItemEvent(player, ground.item, 0);
        playerEvent.setCancelled(true);
        listener.onItemPickup(playerEvent);
        assertEquals(0, inventory.accepted);

        ground.data.clear();
        InventoryPickupItemEvent hopperEvent = new InventoryPickupItemEvent(inventory.inventory, ground.item);
        listener.onHopperPickup(hopperEvent);

        assertFalse(hopperEvent.isCancelled());
        assertEquals(0, inventory.accepted);
        assertFalse(ground.data.containsKey(Keys.STACK_AMOUNT));
    }

    private StackedItemDestination destination(ToIntFunction<ItemStack> insert) {
        return new StackedItemDestination() {
            @Override
            public boolean isSafeOnCurrentThread() {
                return true;
            }

            @Override
            public int insert(ItemStack offered) {
                return insert.applyAsInt(offered);
            }
        };
    }

    private void assertResult(StackedItemTransferResult result, long transferred, long remaining, Status status) {
        assertEquals(BigInteger.valueOf(transferred), result.transferred());
        assertEquals(BigInteger.valueOf(remaining), result.remaining());
        assertEquals(status, result.status());
    }

    private final class GroundItem {
        private final Map<NamespacedKey, Object> data = new HashMap<>();
        private final Item item;
        private ItemStack representation;
        private boolean valid = true;
        private boolean failNameUpdates;
        private boolean failAmountWrites;

        private GroundItem(BigInteger amount, int maximum) {
            representation = new TaggedItemStack(maximum, "custom:enchanted-item");
            data.put(Keys.STACK_AMOUNT, amount.toString());
            PersistentDataContainer pdc = proxy(PersistentDataContainer.class, (instance, method, args) -> switch (method.getName()) {
                case "get" -> data.get(args[0]);
                case "has" -> data.containsKey(args[0]);
                case "set" -> {
                    if (failAmountWrites && Keys.STACK_AMOUNT.equals(args[0])) {
                        throw new IllegalStateException("Source amount persistence failed");
                    }
                    yield data.put((NamespacedKey) args[0], args[2]);
                }
                case "remove" -> data.remove(args[0]);
                default -> defaultValue(method.getReturnType());
            });
            UUID id = UUID.randomUUID();
            item = proxy(Item.class, (instance, method, args) -> switch (method.getName()) {
                case "getUniqueId" -> id;
                case "getPersistentDataContainer" -> pdc;
                case "getItemStack" -> representation.clone();
                case "setItemStack" -> {
                    representation = ((ItemStack) args[0]).clone();
                    yield null;
                }
                case "isValid" -> valid;
                case "isDead" -> !valid;
                case "remove" -> {
                    valid = false;
                    yield null;
                }
                case "getWorld" -> world;
                case "getLocation" -> new Location(world, 8, 64, 8);
                case "customName", "setCustomNameVisible" -> {
                    if (failNameUpdates) {
                        throw new IllegalStateException("Name rendering failed");
                    }
                    yield null;
                }
                default -> defaultValue(method.getReturnType());
            });
        }

        private StackedItem stack() {
            return new StackedItemImpl(item, formatter);
        }
    }

    private final class ReceivingInventory {
        private final Inventory inventory;
        private int capacity;
        private int accepted;
        private Runnable beforeInsert = () -> { };
        private boolean failInsertAfterAcceptance;
        private boolean failRollback;
        private ItemStack compatibleItem;

        private ReceivingInventory(int capacity) {
            this.capacity = capacity;
            inventory = proxy(PlayerInventory.class, (instance, method, args) -> switch (method.getName()) {
                case "getLocation" -> new Location(world, 8, 64, 8);
                case "getHolder" -> null;
                case "getStorageContents", "getContents" -> new ItemStack[5];
                case "getSize" -> 5;
                case "getMaxStackSize" -> 64;
                case "setStorageContents" -> {
                    if (failRollback) {
                        throw new IllegalStateException("Inventory rollback failed");
                    }
                    yield null;
                }
                case "addItem" -> {
                    beforeInsert.run();
                    ItemStack offered = ((ItemStack[]) args[0])[0];
                    int inserted = compatibleItem == null || compatibleItem.isSimilar(offered) ? Math.min(this.capacity, offered.getAmount()) : 0;
                    this.capacity -= inserted;
                    accepted += inserted;
                    if (failInsertAfterAcceptance) {
                        throw new IllegalStateException("Inventory failed after inserting items");
                    }
                    if (inserted == offered.getAmount()) {
                        yield new HashMap<Integer, ItemStack>();
                    }
                    ItemStack leftover = offered.clone();
                    leftover.setAmount(offered.getAmount() - inserted);
                    yield new HashMap<>(Map.of(0, leftover));
                }
                default -> defaultValue(method.getReturnType());
            });
        }
    }

    private static final class TaggedItemStack extends ItemStack {
        private final int maximum;
        private final String identity;

        private TaggedItemStack(int maximum, String identity) {
            super(Material.DIAMOND);
            this.maximum = maximum;
            this.identity = identity;
        }

        @Override
        public int getMaxStackSize() {
            return maximum;
        }

        @Override
        public TaggedItemStack clone() {
            TaggedItemStack copy = new TaggedItemStack(maximum, identity);
            copy.setAmount(getAmount());
            return copy;
        }

        @Override
        public boolean isSimilar(ItemStack other) {
            return other instanceof TaggedItemStack tagged && identity.equals(tagged.identity);
        }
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
