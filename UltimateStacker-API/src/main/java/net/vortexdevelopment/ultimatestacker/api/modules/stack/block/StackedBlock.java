package net.vortexdevelopment.ultimatestacker.api.modules.stack.block;

import com.songoda.core.text.hologram.HologramDisplay;
import net.vortexdevelopment.ultimatestacker.api.common.Stackable;
import org.bukkit.Location;

import java.math.BigInteger;

public interface StackedBlock extends Stackable, HologramDisplay {

    /**
     * Gets the display name of the stacked block.
     *
     * @return The display name.
     */
    String getDisplayName();

    /**
     * Gets the location of the stacked block.
     *
     * @return The location.
     */
    Location getLocation();

}
