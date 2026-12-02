package com.songoda.ultimatestacker;

import com.songoda.core.SongodaPlugin;
import com.songoda.core.compatibility.KnownServerVersions;
import com.songoda.core.hooks.MobStackingHooks;
import com.songoda.ultimatestacker.api.event.plugin.UltimateStackerLoadEvent;
import com.songoda.ultimatestacker.migration.database.ImportLegacyStackDataMigration;
import com.songoda.ultimatestacker.migration.database.SpawnerUpgradeSchemaMigration;
import com.songoda.ultimatestacker.loot.reader.LootableReader;
import com.songoda.ultimatestacker.migration.LegacyConfigurationMigration;
import com.songoda.ultimatestacker.migration.LegacyLanguageMigration;
import com.songoda.ultimatestacker.stack.block.StackedBlockManagerImpl;
import com.songoda.ultimatestacker.stack.spawner.StackedSpawnerManagerImpl;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Root;
import net.vortexdevelopment.vinject.annotation.template.TemplateDependency;
import net.vortexdevelopment.vinject.di.DependencyRepository;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Root(
        packageName = "com.songoda.ultimatestacker",
        includedPackages = "com.songoda.core",
        createInstance = false,
        templateDependencies = {
                @TemplateDependency(groupId = "com.songoda", artifactId = "SongodaCore", version = "5.0.4-SNAPSHOT")
        }
)
public final class UltimateStacker extends SongodaPlugin {

    @Inject
    private StackedBlockManagerImpl stackedBlockManager;

    @Inject
    private StackedSpawnerManagerImpl stackedSpawnerManager;

    @Override
    protected void verifyLicense() {
    }

    @Override
    protected @NotNull KnownServerVersions getMinimumServerVersion() {
        return KnownServerVersions.V1_18_2;
    }

    @Override
    public void onPreComponentLoad() {
        LootableReader.read(this);
    }

    @Override
    public void onPluginLoad() {
        MobStackingHooks.registerFlags();
        LegacyConfigurationMigration.migrate(this);
        LegacyLanguageMigration.migrate(this);
        initDatabase(new ImportLegacyStackDataMigration(), new SpawnerUpgradeSchemaMigration());
    }

    @Override
    protected void onPluginEnable() {
        stackedBlockManager.loadLoadedWorlds();
        stackedSpawnerManager.loadLoadedWorlds();
        DependencyRepository.getInstance().getEventManager().emitEvent("ultimatestacker.load");
        Bukkit.getPluginManager().callEvent(new UltimateStackerLoadEvent());
    }

    @Override
    protected void onPluginDisable() {

    }

    @Override
    protected @Nullable Integer getBstatsPluginId() {
        return 29098;
    }
}

