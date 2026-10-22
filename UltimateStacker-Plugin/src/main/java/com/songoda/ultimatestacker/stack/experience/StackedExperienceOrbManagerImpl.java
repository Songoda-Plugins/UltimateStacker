package com.songoda.ultimatestacker.stack.experience;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.api.modules.stack.experience.StackedExperienceOrb;
import com.songoda.ultimatestacker.api.modules.stack.experience.StackedExperienceOrbManager;
import com.songoda.ultimatestacker.config.ExperienceConfig;
import com.songoda.ultimatestacker.stack.entity.merge.MobStackCandidates;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.jetbrains.annotations.NotNull;

@Component
public class StackedExperienceOrbManagerImpl implements StackedExperienceOrbManager {

    @Inject
    private ExperienceConfig config;

    @Override
    public boolean isEnabled() {
        return config.isEnabled();
    }

    @Override
    public @NotNull StackedExperienceOrb getStackedOrb(@NotNull ExperienceOrb orb) {
        if (!SchedulerUtils.isOwnedByCurrentRegion(orb)) {
            throw new IllegalStateException("The current region does not own this experience orb.");
        }
        return new StackedExperienceOrbImpl(orb, config);
    }

    @Override
    public void handleOrbSpawn(@NotNull ExperienceOrb orb) {
        if (!isEnabled() || !SchedulerUtils.isOwnedByCurrentRegion(orb)) {
            return;
        }
        if (config.getDisabledWorlds() != null && config.getDisabledWorlds().contains(orb.getWorld().getName())) {
            return;
        }

        StackedExperienceOrb stackedOrb = getStackedOrb(orb);
        if (stackedOrb.isFull()) {
            return;
        }

        double configuredRadius = config.getMergeRadius();
        double radius = Double.isFinite(configuredRadius) ? Math.max(0.0, configuredRadius) : 0.0;

        for (Entity entity : MobStackCandidates.around(orb, radius)) {
            if (!(entity instanceof ExperienceOrb otherOrb)) {
                continue;
            }
            if (!SchedulerUtils.isOwnedByCurrentRegion(otherOrb)) {
                continue;
            }
            if (otherOrb.equals(orb)) {
                continue;
            }
            if (otherOrb.isDead() || !otherOrb.isValid()) {
                continue;
            }

            StackedExperienceOrb otherStacked = getStackedOrb(otherOrb);
            if (otherStacked.isFull()) {
                continue;
            }

            // Try to merge otherOrb into orb
            // We favor keeping 'orb' (the new one) or 'otherOrb' (existing)?
            // Usually we merge INTO the existing one to minimize movement/teleporting visual glitches?
            // But let's stick to the convention: if 'orb' just spawned, look for existing ones to merge INTO.

            // Actually, handleOrbMerge logic: Target keeps value, Source is removed.
            // Let's try to merge 'orb' (newly spawned) INTO 'otherOrb' (existing).
            if (mergeOrbs(otherStacked, stackedOrb)) {
                return; // 'orb' is removed, stop processing
            }
        }
    }

    /**
     * Merges source into target.
     *
     * @param target The orb to keep.
     * @param source The orb to remove.
     * @return True if source was completely merged and removed.
     */
    private boolean mergeOrbs(StackedExperienceOrb target, StackedExperienceOrb source) {
        int space = Math.max(1, config.getMaxValue()) - target.getValue();
        if (space <= 0) {
            return false;
        }

        int sourceValue = source.getValue();
        int transfer = Math.min(space, sourceValue);

        if (transfer > 0) {
            target.addValue(transfer);
            source.addValue(-transfer); // Remove value from source

            // If source is empty, it's removed by the implementation logic of addValue(negative) -> updateOrb -> remove if <= 0
            // But let's be explicit
            if (source.getValue() <= 0) {
                source.getEntity().remove();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean handleOrbMerge(@NotNull ExperienceOrb target, @NotNull ExperienceOrb source) {
        if (!isEnabled() || !SchedulerUtils.isOwnedByCurrentRegion(target) || !SchedulerUtils.isOwnedByCurrentRegion(source)) {
            return false;
        }
        if (config.getDisabledWorlds() != null && config.getDisabledWorlds().contains(target.getWorld().getName())) {
            return false;
        }

        StackedExperienceOrb targetStacked = getStackedOrb(target);
        StackedExperienceOrb sourceStacked = getStackedOrb(source);

        mergeOrbs(targetStacked, sourceStacked);
        return true;
    }
}
