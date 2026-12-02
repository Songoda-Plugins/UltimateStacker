---
title: "Stacked item transfer API"
description: "Transfer dropped UltimateStacker item stacks into player inventories, hoppers, or custom storage while preserving the remaining quantity."
order: 1
hidden: false
---

# Stacked item transfer API

Use <Text color="#38bdf8"><code>UltimateStackerApi.getItemManager().transferTo(...)</code></Text> to insert a dropped stack into a Bukkit inventory or custom storage. The service transfers as much as the destination accepts, preserves item metadata, and leaves the remainder on the dropped entity. Player and hopper pickups use the same inventory transfer path.

These examples describe the current development source API. They do not establish availability in a published release. Compile against the matching UltimateStacker API artifact and declare UltimateStacker as a plugin dependency when your integration requires it.

## Bukkit inventories

Call the service synchronously on the Paper main thread or the Folia region owning both the source item and the destination inventory. Cross-region transfers are rejected; the service does not schedule part of a transfer on another region.

```java
import com.songoda.ultimatestacker.api.UltimateStackerApi;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItem;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemManager;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemTransferResult;
import org.bukkit.entity.Item;
import org.bukkit.inventory.Inventory;

public final class InventoryCollection {

    private InventoryCollection() {
    }

    public static StackedItemTransferResult collect(Inventory inventory, Item droppedItem) {
        StackedItemManager manager = UltimateStackerApi.getItemManager();
        if (manager == null) {
            throw new IllegalStateException("UltimateStacker item service is unavailable");
        }
        StackedItem source = manager.getStackedItem(droppedItem);
        if (source == null) {
            throw new IllegalArgumentException("Item is not an accessible UltimateStacker stack");
        }
        return manager.transferTo(inventory, source);
    }
}
```

The destination may be a player inventory, hopper, hopper minecart, or another Bukkit inventory with an identifiable owner. Holderless inventories and storage with custom thread ownership must use an explicit destination adapter.

Each pickup handles one dropped entity, including its entire stored quantity when space allows. For example, a hopper with room for 100 items takes 100 from a dropped stack of 500 and leaves 400 on the ground. Items retain their names, enchantments, persistent item data, and other metadata. The dropped entity's hologram name is not added to the inventory items.

When calling from your own Bukkit pickup listener, cancel vanilla pickup before invoking the service for a recognized stack. Respect an event that another plugin has already cancelled. The API itself does not fire or cancel pickup events.

## Custom storage adapters

Implement <Text color="#38bdf8"><code>StackedItemDestination</code></Text> when storage does not implement Bukkit's inventory contract or has no identifiable Bukkit owner. The same overload accepts a <Text color="#38bdf8"><code>StackedItem</code></Text> source.

```java
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemDestination;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public final class CustomStorageDestination implements StackedItemDestination {

    private final AtomicStorage storage;

    public CustomStorageDestination(AtomicStorage storage) {
        this.storage = storage;
    }

    @Override
    public boolean isSafeOnCurrentThread() {
        return storage.isOwnedByCurrentThread();
    }

    @Override
    public int insert(@NotNull ItemStack offered) {
        return storage.insertAtomically(offered);
    }

    public interface AtomicStorage {
        boolean isOwnedByCurrentThread();

        int insertAtomically(ItemStack offered);
    }
}
```

Implement the example's storage interface using your storage system, then call <Text color="#38bdf8"><code>manager.transferTo(new CustomStorageDestination(storage), source)</code></Text>. Its insertion operation must satisfy all of these requirements:

- Return the exact number accepted, between zero and the original offered amount. Items must already be stored when the method returns.
- If insertion throws, leave storage unchanged for that call. Earlier successful batches remain committed.
- Preserve item metadata. The offered stack is a clone and may be modified during insertion, but must not be retained or inserted later.
- Confirm thread ownership without accessing Bukkit objects belonging to another region.
- Do not mutate the source item or recursively transfer it. Recursive transfers and guarded stack mutations are rejected.

The service offers normal-sized batches and stops when a batch is only partly accepted. It persists each accepted quantity before offering the next batch. Adapter exceptions and invalid return counts stop the transfer and are logged. Duplication safety depends on custom storage honoring this atomic insertion contract; storage that mutates and then throws violates it.

## Transfer results

The result exposes <Text color="#38bdf8"><code>transferred()</code></Text>, <Text color="#38bdf8"><code>remaining()</code></Text>, and <Text color="#38bdf8"><code>status()</code></Text>. Quantities use <Text color="#38bdf8"><code>BigInteger</code></Text> because dropped stacks may exceed vanilla stack sizes.

| Status | Meaning |
| --- | --- |
| `COMPLETE` | All items were accepted and the source was exhausted. |
| `PARTIAL` | Some items were accepted; the remainder stays on the source. |
| `NO_SPACE` | The destination accepted no items because it had no compatible capacity. |
| `REJECTED` | Safe ownership, a valid source, or exclusive source access could not be established. |
| `DESTINATION_ERROR` | The destination threw, returned an invalid count, or accepted items whose source accounting could not be persisted. Earlier confirmed batches remain committed. |

For a rejected source that cannot safely be inspected, the result uses zero for the unavailable remaining quantity. That value does not mean an inaccessible source is empty. Inspect the status before interpreting the quantities. Do not automatically retry a batch after an adapter contract violation: its actual insertion outcome may be unknown.

For a quarantined accounting failure, <Text color="#38bdf8"><code>remaining()</code></Text> is the expected remainder after the confirmed acceptance. It is not proof that this value was persisted to the source entity. Compare the destination contents and the live source PDC before reconciling the transfer; result quantities alone cannot establish the stored state after an uncertain failure.

The older <Text color="#38bdf8"><code>handleItemPickup</code></Text> methods remain available for existing integrations. Use the new transfer methods when your code needs the accepted quantity and stopping reason.

## Uncertain outcomes and recovery

An invalid accepted count, a failed inventory rollback, or a failure to persist an accepted quantity can make the actual transfer outcome uncertain. UltimateStacker quarantines the source item in these cases. Quarantine blocks further pickup, merging, and stack mutations to prevent the same quantity from being offered again. The plugin never clears quarantine automatically.

The quarantine marker is stored as a string on the item entity under the UltimateStacker namespace with the key <Text color="#38bdf8"><code>item_transfer_uncertain</code></Text>. An in-memory quarantine also remains active for the server session. If writing the marker fails, the log reports that only the in-memory protection remains; reconcile the item before restarting.

An administrator must inspect the logged failure, compare the source quantity with the destination contents, and correct the totals before removing the marker using an external PDC inspection tool. Removing the persistent marker alone does not release the in-memory quarantine during the current session. After reconciliation and marker removal, restart the server to discard the session guard. Do not clear the marker or restart solely to retry an unresolved transfer.
