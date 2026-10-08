package net.vortexdevelopment.ultimatestacker.stack.experience.listener;

import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.lifecycle.PostConstruct;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConditional;
import com.songoda.core.SongodaPlugin;
import com.songoda.core.vinject.annotation.RegisterListener;
import net.vortexdevelopment.ultimatestacker.config.ExperienceConfig;
import net.vortexdevelopment.ultimatestacker.stack.experience.StackedExperienceOrbManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntitySpawnEvent;

@RegisterListener
@YamlConditional(configuration = ExperienceConfig.class, path = "Modules.Experience.Enabled")
public class ExperienceOrbListener implements Listener {

    private static final String PAPER_ORB_MERGE_EVENT = "com.destroystokyo.paper.event.entity.ExperienceOrbMergeEvent";

    @Inject
    private StackedExperienceOrbManager manager;

    @PostConstruct
    public void registerPaperOrbMergeIfPresent() {
        try {
            @SuppressWarnings("unchecked")
            Class<? extends Event> mergeClass = (Class<? extends Event>) Class.forName(PAPER_ORB_MERGE_EVENT);
            Bukkit.getPluginManager().registerEvent(
                    mergeClass,
                    this,
                    EventPriority.HIGH,
                    (listener, event) -> handlePaperOrbMerge(event),
                    SongodaPlugin.getInstance(),
                    true);
        } catch (ClassNotFoundException | ClassCastException ignored) {
            // Spigot (no Paper merge event): spawn handling still applies
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(EntitySpawnEvent event) {
        if (event.getEntity() instanceof ExperienceOrb orb) {
            manager.handleOrbSpawn(orb);
        }
    }

    private void handlePaperOrbMerge(Event event) {
        if (!manager.isEnabled()) {
            return;
        }
        try {
            Object target = event.getClass().getMethod("getMergeTarget").invoke(event);
            Object source = event.getClass().getMethod("getMergeSource").invoke(event);
            if (!(target instanceof ExperienceOrb tb) || !(source instanceof ExperienceOrb sb)) {
                return;
            }
            manager.handleOrbMerge(tb, sb);
            event.getClass().getMethod("setCancelled", boolean.class).invoke(event, true);
        } catch (ReflectiveOperationException ignored) {
        }
    }
}
