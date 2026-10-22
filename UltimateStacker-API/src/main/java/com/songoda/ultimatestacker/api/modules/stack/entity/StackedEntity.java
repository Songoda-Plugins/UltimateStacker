package com.songoda.ultimatestacker.api.modules.stack.entity;

import com.songoda.ultimatestacker.api.common.Stackable;
import org.bukkit.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a tracked stack of otherwise similar living entities.
 * <p>
 * On Folia, this is a region-affine view of a live entity. Methods that access the host entity or persist stack
 * changes must be called from that entity's owning region. Do not retain the returned Bukkit entity and access it
 * from another region or the global scheduler.
 */
public interface StackedEntity extends Stackable {

    /**
     * Returns the live Bukkit entity that represents this stack in the world. On Folia, access to this entity must
     * stay on its owning region even if the reference is retained.
     *
     * @return the host living entity
     */
    @NotNull LivingEntity getHostEntity();
}
