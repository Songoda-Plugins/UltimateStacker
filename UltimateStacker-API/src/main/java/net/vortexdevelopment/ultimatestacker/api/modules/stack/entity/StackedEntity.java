package net.vortexdevelopment.ultimatestacker.api.modules.stack.entity;

import net.vortexdevelopment.ultimatestacker.api.common.Stackable;
import org.bukkit.entity.LivingEntity;

public interface StackedEntity extends Stackable {

    /**
     * Retrieves the underlying LivingEntity that is being stacked.
     *
     * @return The LivingEntity associated with this StackedEntity.
     */
    LivingEntity getEntity();
}
