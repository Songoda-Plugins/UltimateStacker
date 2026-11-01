package com.songoda.ultimatestacker.api.modules.stack.item;

import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;
import java.util.Objects;

/**
 * Outcome of a synchronous stacked-item transfer.
 *
 * @param transferred total quantity confirmed accepted during this transfer
 * @param remaining quantity left on the source; zero when a rejected source could not safely be
 *                  inspected, which does not imply that inaccessible source is empty. On an
 *                  uncertain error this is the expected remainder from confirmed counts, not
 *                  proof that source persistence succeeded; reconcile quarantined sources
 * @param status reason the transfer completed or stopped
 */
public record StackedItemTransferResult(@NotNull BigInteger transferred, @NotNull BigInteger remaining, @NotNull Status status) {

    /**
     * Creates a result with nonnegative quantities.
     *
     * @param transferred quantity confirmed accepted
     * @param remaining quantity left, or zero if unavailable on rejection
     * @param status transfer outcome
     */
    public StackedItemTransferResult {
        Objects.requireNonNull(transferred, "transferred");
        Objects.requireNonNull(remaining, "remaining");
        Objects.requireNonNull(status, "status");
        if (transferred.signum() < 0 || remaining.signum() < 0) {
            throw new IllegalArgumentException("Transfer quantities cannot be negative");
        }
    }

    /**
     * Reason a transfer completed or stopped.
     */
    public enum Status {
        /** All items were transferred and the source was exhausted. */
        COMPLETE,
        /** Some items were transferred and the destination could not accept the rest. */
        PARTIAL,
        /** The destination accepted no items because it had no compatible capacity. */
        NO_SPACE,
        /** The source or destination could not safely participate, or the source was busy. */
        REJECTED,
        /** Insertion or accounting failed; an uncertain source is quarantined against automatic retries. */
        DESTINATION_ERROR
    }
}
