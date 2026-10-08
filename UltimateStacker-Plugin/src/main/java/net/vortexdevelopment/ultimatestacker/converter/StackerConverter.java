package net.vortexdevelopment.ultimatestacker.converter;

import org.bukkit.command.CommandSender;

public abstract class StackerConverter {

    /**
     * Gets the name of the plugin this converter is for.
     * @return The plugin name
     */
    public abstract String getName();

    /**
     * Executes the conversion process.
     * @param sender The command sender initiating the conversion
     */
    public abstract void convert(CommandSender sender);
}
