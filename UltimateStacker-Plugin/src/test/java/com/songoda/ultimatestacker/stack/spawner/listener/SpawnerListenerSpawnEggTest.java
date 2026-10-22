package com.songoda.ultimatestacker.stack.spawner.listener;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class SpawnerListenerSpawnEggTest {

    @Test
    public void resolvesEntityTypeFromSpawnEggMaterial() {
        assertEquals(EntityType.CHICKEN,
                SpawnerListener.getSpawnEggEntityType(new ItemStack(Material.CHICKEN_SPAWN_EGG)));
    }

    @Test
    public void ignoresNonSpawnEggItems() {
        assertNull(SpawnerListener.getSpawnEggEntityType(new ItemStack(Material.SPAWNER)));
    }
}
