package com.songoda.ultimatestacker.stack.experience;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.modules.stack.experience.StackedExperienceOrb;
import com.songoda.ultimatestacker.config.ExperienceConfig;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

public class StackedExperienceOrbImpl implements StackedExperienceOrb {

    private final ExperienceOrb orb;
    private final int maxValue;
    private volatile int value;

    public StackedExperienceOrbImpl(@NotNull ExperienceOrb orb, @NotNull ExperienceConfig config) {
        this.orb = orb;
        requireOrbOwner();
        this.value = getStoredValue(orb);
        this.maxValue = Math.max(1, config.getMaxValue());
        updateOrb();
    }

    public StackedExperienceOrbImpl(@NotNull ExperienceOrb orb, int value, @NotNull ExperienceConfig config) {
        this.orb = orb;
        requireOrbOwner();
        this.value = Math.max(0, value);
        this.maxValue = Math.max(1, config.getMaxValue());
        updateOrb();
    }

    private int getStoredValue(ExperienceOrb orb) {
        PersistentDataContainer pdc = orb.getPersistentDataContainer();
        Integer stored = pdc.get(Keys.EXPERIENCE_VALUE, PersistentDataType.INTEGER);
        if (stored != null && stored > 0) {
            return stored;
        }
        return orb.getExperience();
    }

    private void updateOrb() {
        requireOrbOwner();
        if (value <= 0) {
            orb.remove();
            return;
        }

        // Update persistent data
        PersistentDataContainer pdc = orb.getPersistentDataContainer();
        pdc.set(Keys.EXPERIENCE_VALUE, PersistentDataType.INTEGER, value);

        // Update vanilla value
        // We set the vanilla value to the stored value, but cap it if strictly needed by vanilla mechanics
        // However, ExperienceOrb.setExperience supports int, so generally safe unless very large.
        // If it's too large for visual or other plugins, we might need to clamp, but for now we trust int range.
        orb.setExperience(value);
    }

    @Override
    public int getValue() {
        return value;
    }

    @Override
    public void setValue(int value) {
        requireOrbOwner();
        this.value = Math.max(0, value);
        updateOrb();
    }

    @Override
    public void addValue(int value) {
        requireOrbOwner();
        this.value = Math.max(0, Math.addExact(this.value, value));
        updateOrb();
    }

    @Override
    public @NotNull ExperienceOrb getEntity() {
        requireOrbOwner();
        return orb;
    }

    @Override
    public boolean isFull() {
        return value >= maxValue;
    }

    private void requireOrbOwner() {
        SchedulerUtils.requireFoliaOwnedByCurrentRegion(orb, "Stacked experience orb access");
    }
}
