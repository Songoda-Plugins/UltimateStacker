package net.vortexdevelopment.ultimatestacker.api;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.core.vinject.annotation.Api;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.block.StackedBlockManager;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.entity.StackedEntityManager;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.item.StackedItemManager;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.spawner.StackedSpawnerManager;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

@Api
public final class UltimateStackerApi {

    @Inject
    @Getter private static Plugin plugin;

    @Inject @Nullable @Getter
    private static StackedBlockManager blockManager;

    @Inject @Nullable @Getter
    private static StackedEntityManager entityManager;

    @Inject @Nullable @Getter
    private static StackedItemManager itemManager;

    @Inject @Nullable @Getter
    private static StackedSpawnerManager spawnerManager;
}
