package com.songoda.ultimatestacker.stack.entity.merge;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.event.entity.MobStackEvent;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.stack.entity.StackedEntityImpl;
import com.songoda.ultimatestacker.stack.entity.StackedEntityManagerImpl;
import com.songoda.ultimatestacker.stack.entity.display.MobNameDisplayHandler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class MobBatchMergeHandler {

    private MobBatchMergeHandler() {
    }

    public static void mergeBatch(
            LivingEntity target,
            Collection<LivingEntity> candidates,
            StackedEntityManagerImpl manager,
            MobConfig mobConfig,
            ThreadLocal<Set<UUID>> mergingEntities
    ) {
        if (target == null || candidates == null || candidates.isEmpty() || (candidates.size() <= 1 && candidates.contains(target))) {
            return;
        }
        if (!SchedulerUtils.isOwnedByCurrentRegion(target)) {
            return;
        }
        if (!manager.canStack(target)) {
            return;
        }
        BigInteger maximum = manager.getMaximumStackSize(target.getType());
        StackedEntityImpl targetStack = new StackedEntityImpl(target);
        BigInteger originalAmount = targetStack.getAmount();
        BigInteger available = maximum.subtract(originalAmount);
        if (available.signum() <= 0) {
            return;
        }
        List<StackTransfer> transfers = new ArrayList<>();
        Set<UUID> ids = new HashSet<>();
        ids.add(target.getUniqueId());
        for (LivingEntity source : candidates) {
            if (source == target || !SchedulerUtils.isOwnedByCurrentRegion(source)
                    || !source.getWorld().equals(target.getWorld()) || !manager.canStack(source) || !manager.isSimilar(target, source)
                    || !ids.add(source.getUniqueId())) {
                continue;
            }
            StackedEntityImpl sourceStack = new StackedEntityImpl(source);
            BigInteger sourceAmount = sourceStack.getAmount();
            if (manager.exceedsChunkStackLimit(target, originalAmount, sourceAmount)) {
                continue;
            }
            BigInteger amount = sourceAmount.min(available);
            transfers.add(new StackTransfer(source, sourceStack, sourceAmount, amount, source.getLocation().clone(),
                    source.getPersistentDataContainer().get(Keys.STACK_AMOUNT, PersistentDataType.STRING)));
            available = available.subtract(amount);
            if (available.signum() == 0) {
                break;
            }
        }
        if (transfers.isEmpty()) {
            return;
        }
        Set<UUID> active = mergingEntities.get();
        if (active != null && ids.stream().anyMatch(active::contains)) {
            return;
        }
        if (active == null) {
            active = new HashSet<>();
            mergingEntities.set(active);
        }
        active.addAll(ids);
        try {
            String targetData = target.getPersistentDataContainer().get(Keys.STACK_AMOUNT, PersistentDataType.STRING);
            Location targetLocation = target.getLocation().clone();
            MobStackEvent event = new MobStackEvent(targetStack);
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled() || !SchedulerUtils.isOwnedByCurrentRegion(target) || !manager.canStack(target)
                    || !targetLocation.equals(target.getLocation()) || !maximum.equals(manager.getMaximumStackSize(target.getType()))
                    || !Objects.equals(targetData, target.getPersistentDataContainer().get(Keys.STACK_AMOUNT, PersistentDataType.STRING))) {
                return;
            }
            for (StackTransfer transfer : transfers) {
                LivingEntity source = transfer.entity();
                if (!SchedulerUtils.isOwnedByCurrentRegion(source) || !manager.canStack(source) || !manager.isSimilar(target, source)
                        || !transfer.location().equals(source.getLocation())
                        || !Objects.equals(transfer.rawAmount(), source.getPersistentDataContainer().get(Keys.STACK_AMOUNT, PersistentDataType.STRING))
                        || manager.exceedsChunkStackLimit(target, originalAmount, transfer.originalAmount())) {
                    return;
                }
            }
            targetStack.setAmount(maximum.subtract(available));
            for (StackTransfer transfer : transfers) {
                BigInteger remaining = transfer.originalAmount().subtract(transfer.amount());
                if (remaining.signum() > 0) {
                    transfer.stack().setAmount(remaining);
                    transfer.entity().getPersistentDataContainer().remove(Keys.STACK_SESSION);
                    if (mobConfig.isDisplayStackInName()) {
                        manager.updateName(transfer.stack());
                    }
                } else {
                    transfer.entity().remove();
                }
            }
            target.getPersistentDataContainer().remove(Keys.STACK_SESSION);
            if (mobConfig.isDisplayStackInName()) {
                manager.updateName(targetStack);
            }
        } finally {
            active.removeAll(ids);
            if (active.isEmpty()) {
                mergingEntities.remove();
            }
        }
    }

    private record StackTransfer(
            LivingEntity entity,
            StackedEntityImpl stack,
            BigInteger originalAmount,
            BigInteger amount,
            Location location,
            String rawAmount
    ) {
    }
}
