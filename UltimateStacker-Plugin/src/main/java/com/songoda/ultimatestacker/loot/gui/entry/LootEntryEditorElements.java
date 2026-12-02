package com.songoda.ultimatestacker.loot.gui.entry;

import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.di.DependencyContainer;

import java.util.Collection;
import java.util.List;

@Component
public class LootEntryEditorElements {

    private volatile List<LootEntryEditorElement> elements;

    public void render(LootEntryEditorContext context) {
        List<LootEntryEditorElement> currentElements = elements;
        if (currentElements == null) {
            synchronized (this) {
                currentElements = elements;
                if (currentElements == null) {
                    Collection<LootEntryEditorElement> collectedElements = DependencyContainer.getInstance()
                            .collectElements(LootEntryEditorElement.class);
                    currentElements = List.copyOf(collectedElements);
                    elements = currentElements;
                }
            }
        }

        for (LootEntryEditorElement element : currentElements) {
            element.render(context);
        }
    }
}
