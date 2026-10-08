package net.vortexdevelopment.ultimatestacker.stack.experience;

import net.vortexdevelopment.vinject.di.DependencyRepository;
import net.vortexdevelopment.ultimatestacker.UltimateStacker;
import net.vortexdevelopment.ultimatestacker.config.ExperienceConfig;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

public class StackedExperienceOrbImpl implements StackedExperienceOrb {

    public static final NamespacedKey STACK_VALUE_KEY = new NamespacedKey(UltimateStacker.getInstance(), "stack_value");

    private final ExperienceOrb orb;
    private int value;
    private final int maxValue;

    public StackedExperienceOrbImpl(@NotNull ExperienceOrb orb) {
        this.orb = orb;
        this.value = getStoredValue(orb);
        this.maxValue = getMaxValue();
        updateOrb();
    }

    public StackedExperienceOrbImpl(@NotNull ExperienceOrb orb, int value) {
        this.orb = orb;
        this.value = value;
        this.maxValue = getMaxValue();
        updateOrb();
    }

    private int getStoredValue(ExperienceOrb orb) {
        PersistentDataContainer pdc = orb.getPersistentDataContainer();
        Integer stored = pdc.get(STACK_VALUE_KEY, PersistentDataType.INTEGER);
        if (stored != null) {
            return stored;
        }
        return orb.getExperience();
    }

    private int getMaxValue() {
        ExperienceConfig config = DependencyRepository.getInstance().getDependencyOrNull(ExperienceConfig.class);
        return config != null ? config.getMaxValue() : 50000;
    }

    private void updateOrb() {
        if (value <= 0) {
            orb.remove();
            return;
        }
        
        // Update persistent data
        PersistentDataContainer pdc = orb.getPersistentDataContainer();
        pdc.set(STACK_VALUE_KEY, PersistentDataType.INTEGER, value);
        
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
        this.value = value;
        updateOrb();
    }

    @Override
    public void addValue(int value) {
        this.value += value;
        updateOrb();
    }

    @Override
    public @NotNull ExperienceOrb getEntity() {
        return orb;
    }

    @Override
    public boolean isFull() {
        return value >= maxValue;
    }
}
