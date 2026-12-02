package com.songoda.ultimatestacker.converter;

import java.util.Collection;

public interface StackerConverter {

    String getName();

    boolean isAvailable();

    Collection<StackerSnapshot> getSnapshots() throws ReflectiveOperationException;
}
