package com.songoda.ultimatestacker.converter;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;

import java.math.BigInteger;
import java.util.Collection;
import java.util.Map;

public final class ConverterReflection {

    private ConverterReflection() {
    }

    public static Plugin getPlugin(String pluginName) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin(pluginName);
        return plugin != null && plugin.isEnabled() ? plugin : null;
    }

    public static Class<?> loadClass(Plugin plugin, String className) throws ClassNotFoundException {
        return plugin.getClass().getClassLoader().loadClass(className);
    }

    public static Object invoke(Object target, String methodName) throws ReflectiveOperationException {
        return target.getClass().getMethod(methodName).invoke(target);
    }

    public static Object invokeStatic(Class<?> type, String methodName, Class<?>[] parameterTypes, Object... arguments)
            throws ReflectiveOperationException {
        return type.getMethod(methodName, parameterTypes).invoke(null, arguments);
    }

    public static BigInteger amount(Object value) {
        if (value instanceof BigInteger bigInteger) {
            return bigInteger;
        }
        if (value instanceof Number number) {
            try {
                return new BigInteger(number.toString());
            } catch (NumberFormatException exception) {
                return null;
            }
        }
        return null;
    }

    public static Collection<?> values(Object value) {
        if (value instanceof Map<?, ?> map) {
            return map.values();
        }
        if (value instanceof Collection<?> collection) {
            return collection;
        }
        throw new IllegalStateException("Stacker API returned an unsupported stack collection");
    }

    public static Location location(Object value) throws ReflectiveOperationException {
        Object location = invoke(value, "getLocation");
        return location instanceof Location bukkitLocation ? bukkitLocation.clone() : null;
    }

}
