package net.vortexdevelopment.ultimatestacker.config.item;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;

@Data
@NoArgsConstructor
@AllArgsConstructor
@YamlItem
public class MobSetting {

    @Key("Enabled")
    private boolean enabled = true;

    @Key("Max Stack Size")
    private int maxStackSize = -1; // -1 = infinite or global default

    @Key("Display Name")
    private String displayName;

    @Key("Format")
    private String format; // Overrides global format if set

    @Key("Loot.Enabled")
    private boolean customLootEnabled = true;

}
