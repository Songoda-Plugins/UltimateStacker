package com.songoda.ultimatestacker.stack.experience.listener;

import com.destroystokyo.paper.event.entity.ExperienceOrbMergeEvent;
import com.songoda.core.compatibility.ServerProject;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.api.modules.stack.experience.StackedExperienceOrbManager;
import com.songoda.core.vinject.annotation.RegisterListener;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.config.ExperienceConfig;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConditional;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntitySpawnEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RegisterListener
@YamlConditional(configuration = ExperienceConfig.class, path = "Modules.Experience.Enabled")
public class ExperienceOrbListener implements Listener {

    private final Map<ExperienceOrbMergeEvent, OrbMerge> pendingMerges = new ConcurrentHashMap<>();

    @Inject
    private ExperienceConfig config;

    @Inject
    private StackedExperienceOrbManager manager;

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(EntitySpawnEvent event) {
        if (!(event.getEntity() instanceof ExperienceOrb orb)) {
            return;
        }
        if (!ServerProject.isFolia()) {
            manager.handleOrbSpawn(orb);
            return;
        }

        SchedulerUtils.runEntityTaskLater(UltimateStacker.getInstance(), orb, () -> {
            if (SchedulerUtils.isOwnedByCurrentRegion(orb) && orb.isValid() && !orb.isDead()) {
                manager.handleOrbSpawn(orb);
            }
        }, 1L);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExperienceOrbMerge(ExperienceOrbMergeEvent event) {
        if (!manager.isEnabled()) {
            return;
        }

        ExperienceOrb target = event.getMergeTarget();
        ExperienceOrb source = event.getMergeSource();
        if (ServerProject.isFolia()) {
            if (!SchedulerUtils.isOwnedByCurrentRegion(target) || !SchedulerUtils.isOwnedByCurrentRegion(source)) {
                // Prevent a native merge from crossing region ownership and desynchronizing stored orb values.
                event.setCancelled(true);
                return;
            }
        }
        if (config.getDisabledWorlds() != null && config.getDisabledWorlds().contains(target.getWorld().getName())) {
            return;
        }

        event.setCancelled(true);
        pendingMerges.put(event, new OrbMerge(target, source));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onExperienceOrbMergeMonitor(ExperienceOrbMergeEvent event) {
        OrbMerge merge = pendingMerges.remove(event);
        if (merge == null || !event.isCancelled()) {
            return;
        }

        // MONITOR observes the final outcome only. The world mutation is deferred to the next entity tick.
        ExperienceOrb target = merge.target();
        ExperienceOrb source = merge.source();
        SchedulerUtils.runEntityTaskLater(UltimateStacker.getInstance(), target, () -> {
            if (!SchedulerUtils.isOwnedByCurrentRegion(target) || !SchedulerUtils.isOwnedByCurrentRegion(source)) {
                return;
            }
            if (!target.isValid() || target.isDead() || !source.isValid() || source.isDead()) {
                return;
            }
            manager.handleOrbMerge(target, source);
        }, 1L);
    }

    private record OrbMerge(ExperienceOrb target, ExperienceOrb source) {
    }
}
