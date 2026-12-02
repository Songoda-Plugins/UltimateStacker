package com.songoda.ultimatestacker.api.modules.stack.item;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Synchronous destination for transferring a dropped item's stored quantity into custom storage.
 *
 * <p>Each insertion must be atomic: return the exact accepted count, or throw without changing
 * storage. A successful return must mean the items have already been stored. Implementations must
 * preserve item metadata and must not retain the offered stack, defer insertion, mutate the source
 * entity, or recursively transfer that source. Duplication safety depends on this contract.</p>
 */
public interface StackedItemDestination {

    /**
     * Checks whether storage can safely be accessed from the calling thread.
     *
     * <p>This check must not mutate storage or access Bukkit objects owned by another region.
     * Returning {@code true} is an explicit ownership guarantee, including for holderless storage.</p>
     *
     * @return whether insertion may run synchronously on the current thread
     */
    boolean isSafeOnCurrentThread();

    /**
     * Inserts all or part of one cloned, normal-sized item stack.
     *
     * <p>The return value must be between zero and the offered amount inclusive. Throwing must
     * leave storage unchanged for this call; earlier successful calls remain committed. The
     * destination may modify the offered clone during the call, but must determine the accepted
     * count against its original amount.</p>
     *
     * @param offered cloned items with their original metadata and a positive amount no greater
     *                than their normal maximum stack size
     * @return exact number of items accepted during this call
     */
    int insert(@NotNull ItemStack offered);
}
