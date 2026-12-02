package com.songoda.ultimatestacker.stack.item;

import com.songoda.ultimatestacker.stack.item.listener.ItemStackListener;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.Queue;

import static com.songoda.ultimatestacker.fixture.UnwiredFixture.createUnwiredFixture;
import static org.junit.Assert.assertTrue;

public class ItemStackListenerOwnershipTest {

    private final Queue<Boolean> ownershipChecks = new ArrayDeque<>();
    private Field serverField;
    private Object previousServer;
    private boolean primaryThread;

    @Before
    public void installServer() throws ReflectiveOperationException {
        serverField = Bukkit.class.getDeclaredField("server");
        serverField.setAccessible(true);
        previousServer = serverField.get(null);
        serverField.set(null, proxy(Server.class, (instance, method, arguments) -> {
            if (method.getName().equals("isPrimaryThread")) {
                return ownershipChecks.isEmpty() ? primaryThread : ownershipChecks.remove();
            }
            throw new AssertionError("Unexpected server access: " + method.getName());
        }));
    }

    @After
    public void restoreServer() throws IllegalAccessException {
        serverField.set(null, previousServer);
    }

    @Test
    public void entityPickupCancelsBeforeReadingForeignItemData() throws ReflectiveOperationException {
        ownershipChecks.add(true);
        ownershipChecks.add(false);
        EntityPickupItemEvent event = new EntityPickupItemEvent(inaccessible(LivingEntity.class), inaccessible(Item.class), 0);

        listener().onItemPickup(event);

        assertTrue(event.isCancelled());
    }

    @Test
    public void entityPickupCancelsBeforeReadingForeignCollectorData() throws ReflectiveOperationException {
        EntityPickupItemEvent event = new EntityPickupItemEvent(inaccessible(LivingEntity.class), inaccessible(Item.class), 0);

        listener().onItemPickup(event);

        assertTrue(event.isCancelled());
    }

    @Test
    public void hopperPickupCancelsBeforeReadingForeignInventoryContents() throws ReflectiveOperationException {
        ownershipChecks.add(true);
        ownershipChecks.add(false);
        InventoryPickupItemEvent event = new InventoryPickupItemEvent(inventory(inaccessible(Player.class)), inaccessible(Item.class));

        listener().onHopperPickup(event);

        assertTrue(event.isCancelled());
    }

    @Test
    public void mergeCancelsBeforeReadingForeignSourceData() throws ReflectiveOperationException {
        ItemMergeEvent event = new ItemMergeEvent(inaccessible(Item.class), inaccessible(Item.class));

        listener().onMerge(event);

        assertTrue(event.isCancelled());
    }

    @Test
    public void mergeCancelsBeforeReadingForeignTargetData() throws ReflectiveOperationException {
        ownershipChecks.add(true);
        ownershipChecks.add(false);
        ItemMergeEvent event = new ItemMergeEvent(inaccessible(Item.class), inaccessible(Item.class));

        listener().onMerge(event);

        assertTrue(event.isCancelled());
    }

    private ItemStackListener listener() throws ReflectiveOperationException {
        ItemStackListener listener = new ItemStackListener();
        Field manager = ItemStackListener.class.getDeclaredField("itemStackerService");
        manager.setAccessible(true);
        manager.set(listener, createUnwiredFixture(StackedItemManagerImpl.class));
        return listener;
    }

    private Inventory inventory(InventoryHolder holder) {
        return proxy(Inventory.class, (instance, method, arguments) -> {
            if (method.getName().equals("getHolder")) {
                return holder;
            }
            throw new AssertionError("Unexpected inventory access: " + method.getName());
        });
    }

    private <T> T inaccessible(Class<T> type) {
        return proxy(type, (instance, method, arguments) -> {
            throw new AssertionError("Unexpected " + type.getSimpleName() + " access: " + method.getName());
        });
    }

    private <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }
}
