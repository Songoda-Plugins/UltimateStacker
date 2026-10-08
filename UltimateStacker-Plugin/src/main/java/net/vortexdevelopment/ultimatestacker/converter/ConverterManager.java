package net.vortexdevelopment.ultimatestacker.converter;

import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.di.DependencyContainer;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Component
public class ConverterManager {

    public Collection<StackerConverter> getAvailableConverters() {
        return DependencyContainer.getInstance().collectElements(StackerConverter.class);
    }

    public StackerConverter getConverter(String name) {
        for (StackerConverter converter : getAvailableConverters()) {
            if (converter.getName().equalsIgnoreCase(name)) {
                return converter;
            }
        }
        return null;
    }
}
