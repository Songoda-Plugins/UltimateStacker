package net.vortexdevelopment.ultimatestacker;

import com.songoda.core.SongodaPlugin;
import com.songoda.core.compatibility.KnownServerVersions;
import net.vortexdevelopment.vinject.annotation.component.Root;
import net.vortexdevelopment.vinject.annotation.template.TemplateDependency;
import net.vortexdevelopment.ultimatestacker.loot.reader.LootableReader;
import net.vortexdevelopment.ultimatestacker.api.event.plugin.UltimateStackerLoadEvent;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.Nullable;

@Root(
        packageName = "net.vortexdevelopment.ultimatestacker",
        createInstance = false,
        templateDependencies = {
                @TemplateDependency(groupId = "com.songoda", artifactId = "SongodaCore", version = "5.0.0-SNAPSHOT")
        }
)
public final class UltimateStacker extends SongodaPlugin {

    public static UltimateStacker getInstance() {
        return (UltimateStacker) SongodaPlugin.getInstance();
    }

    @Override
    protected void verifyLicense() {}

    @Override
    protected KnownServerVersions getMinimumServerVersion() {
        return KnownServerVersions.V1_18_2;
    }

    @Override
    public void onPreComponentLoad() {
        LootableReader.read(this);
    }

    @Override
    public void onPluginLoad() {
        initDatabase();
    }

    @Override
    protected void onPluginEnable() {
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

