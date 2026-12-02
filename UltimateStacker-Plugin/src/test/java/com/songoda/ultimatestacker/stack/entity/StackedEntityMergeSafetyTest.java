package com.songoda.ultimatestacker.stack.entity;

import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.modules.stack.entity.StackedEntity;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.config.SpawnerConfig;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;
import org.junit.Test;

import java.math.BigInteger;
import java.util.List;

import static com.songoda.ultimatestacker.fixture.UnwiredFixture.createUnwiredFixture;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class StackedEntityMergeSafetyTest extends MobStackTestSupport {

    @Test
    public void publicMergeRejectsItsOwnHostWithoutRemovingIt() {
        Mob mob = mob(EntityType.ZOMBIE, 5);

        assertFalse(manager.mergeStack(mob.entity, mob.entity));

        assertEquals(BigInteger.valueOf(5), mob.amount());
        assertTrue(mob.valid);
        assertEquals(0, mergeEvents);
    }

    @Test
    public void partialMergePreservesArbitrarilyLargeAmounts() throws Exception {
        set(MobConfig.class, config, "maxStackSize", 10);
        Mob target = mob(EntityType.ZOMBIE, 8);
        BigInteger sourceAmount = BigInteger.TEN.pow(40);
        Mob source = mob(EntityType.ZOMBIE, sourceAmount);

        assertTrue(manager.mergeStack(target.entity, source.entity));

        assertEquals(BigInteger.TEN, target.amount());
        assertEquals(sourceAmount.subtract(BigInteger.TWO), source.amount());
        assertEquals(sourceAmount.add(BigInteger.valueOf(8)), target.amount().add(source.amount()));
        assertTrue(source.valid);
    }

    @Test
    public void fullMergePreservesAmountAndRemovesOnlySource() {
        Mob target = mob(EntityType.ZOMBIE, 8);
        Mob source = mob(EntityType.ZOMBIE, 7);

        assertTrue(manager.mergeStack(target.entity, source.entity));

        assertEquals(BigInteger.valueOf(15), target.amount());
        assertTrue(target.valid);
        assertFalse(source.valid);
    }

    @Test
    public void amountMutationInEventIsNotOverwrittenByStaleWrappers() {
        Mob target = mob(EntityType.ZOMBIE, 8);
        Mob source = mob(EntityType.ZOMBIE, 7);
        onMerge = event -> source.data.put(Keys.STACK_AMOUNT, "12");

        assertFalse(manager.mergeStack(target.entity, source.entity));

        assertEquals(BigInteger.valueOf(8), target.amount());
        assertEquals(BigInteger.valueOf(12), source.amount());
        assertTrue(source.valid);
    }

    @Test
    public void targetMutationInEventIsNotOverwrittenByStaleWrappers() {
        Mob target = mob(EntityType.ZOMBIE, 8);
        Mob source = mob(EntityType.ZOMBIE, 7);
        onMerge = event -> new StackedEntityImpl(target.entity).setAmount(BigInteger.valueOf(23));

        assertFalse(manager.mergeStack(target.entity, source.entity));

        assertEquals(BigInteger.valueOf(23), target.amount());
        assertEquals(BigInteger.valueOf(7), source.amount());
        assertTrue(source.valid);
    }

    @Test
    public void eventCannotRecursivelyMergeEitherActiveHost() {
        Mob target = mob(EntityType.ZOMBIE, 8);
        Mob source = mob(EntityType.ZOMBIE, 7);
        Mob third = mob(EntityType.ZOMBIE, 2);
        onMerge = event -> {
            assertFalse(manager.mergeStack(target.entity, source.entity));
            assertFalse(manager.mergeStack(source.entity, third.entity));
        };

        assertTrue(manager.mergeStack(target.entity, source.entity));

        assertEquals(BigInteger.valueOf(15), target.amount());
        assertEquals(BigInteger.TWO, third.amount());
        assertTrue(third.valid);
        assertEquals(1, mergeEvents);
    }

    @Test
    public void cancelledEventReleasesReentrancyGuardForNextAttempt() {
        Mob target = mob(EntityType.ZOMBIE, 8);
        Mob source = mob(EntityType.ZOMBIE, 7);
        onMerge = event -> event.setCancelled(true);
        assertFalse(manager.mergeStack(target.entity, source.entity));

        onMerge = event -> { };

        assertTrue(manager.mergeStack(target.entity, source.entity));
        assertEquals(BigInteger.valueOf(15), target.amount());
        assertEquals(2, mergeEvents);
    }

    @Test
    public void movingHostDuringEventAbortsMerge() {
        Mob target = mob(EntityType.ZOMBIE, 8);
        Mob source = mob(EntityType.ZOMBIE, 7);
        onMerge = event -> source.location.add(1, 0, 0);

        assertFalse(manager.mergeStack(target.entity, source.entity));

        assertEquals(BigInteger.valueOf(8), target.amount());
        assertEquals(BigInteger.valueOf(7), source.amount());
        assertTrue(source.valid);
    }

    @Test
    public void namedMobIsProtectedBeforeInitialPdcOrNameChanges() {
        Mob named = mob(EntityType.ZOMBIE, (BigInteger) null);
        named.name = Component.text("Custom boss");

        manager.handleEntitySpawn(named.entity);

        assertEquals(Component.text("Custom boss"), named.name);
        assertFalse(named.data.containsKey(Keys.STACK_AMOUNT));
        assertTrue(named.valid);
    }

    @Test
    public void sourceTraitMismatchIsRejectedByPublicManager() throws Exception {
        set(MobConfig.class, config, "activeChecks", List.of("SLIME_SIZE"));
        Mob target = mob(EntityType.SLIME, 8);
        Mob source = mob(EntityType.SLIME, 7);
        target.traits.put("getSize", 4);
        source.traits.put("getSize", 1);

        assertFalse(manager.mergeStack(target.entity, source.entity));

        assertEquals(0, mergeEvents);
        assertTrue(source.valid);
    }

    @Test
    public void onlySurfaceAllowsSwimmingAndFlyingEntities() {
        Mob swimmer = mob(EntityType.ZOMBIE, 1);
        swimmer.onGround = false;
        swimmer.swimming = true;
        Mob falling = mob(EntityType.ZOMBIE, 1);
        falling.onGround = false;
        Mob flyer = mob(EntityType.BLAZE, 1);
        flyer.onGround = false;

        assertTrue(manager.canStack(swimmer.entity));
        assertFalse(manager.canStack(falling.entity));
        assertTrue(manager.canStack(flyer.entity));
    }

    @Test
    public void flyingDownwardsOverridesOldestAndYoungestMethods() throws Exception {
        Mob low = mob(EntityType.BLAZE, 1);
        Mob high = mob(EntityType.BLAZE, 1);
        high.location.add(0, 10, 0);
        high.ticks = 100;

        assertSame(low.entity, manager.selectSurvivor(high.entity, low.entity));
        set(MobConfig.class, config, "mergeMethod", MobConfig.MergeMethod.YOUNGEST);
        low.ticks = 200;
        assertSame(low.entity, manager.selectSurvivor(high.entity, low.entity));
    }

    @Test
    public void initialSpawnerStackNeverDiscardsAboveMaximumAmount() throws Exception {
        set(MobConfig.class, config, "maxStackSize", 10);
        set(MobConfig.class, config, "instantStacking", false);
        Mob spawned = mob(EntityType.ZOMBIE, (BigInteger) null);
        spawned.data.put(Keys.INITIAL_STACK, "123");

        manager.handleEntitySpawn(spawned.entity);

        assertEquals(BigInteger.valueOf(123), spawned.amount());
        assertFalse(spawned.data.containsKey(Keys.INITIAL_STACK));
    }

    @Test
    public void restoredLegacyChecksRejectDifferentAiAgeSizeAndProfession() throws Exception {
        assertTraitMismatch("NERFED", EntityType.ZOMBIE, "hasAI", true, false);
        assertTraitMismatch("ZOMBIE_BABY", EntityType.ZOMBIE, "isBaby", true, false);
        assertTraitMismatch("SLIME_SIZE", EntityType.SLIME, "getSize", 1, 4);
        assertTraitMismatch("LLAMA_STRENGTH", EntityType.LLAMA, "getStrength", 1, 4);
        assertTraitMismatch("VILLAGER_PROFESSION", EntityType.VILLAGER, "getProfession", Villager.Profession.FARMER, Villager.Profession.NITWIT);
        assertTraitMismatch("PHANTOM_SIZE", EntityType.PHANTOM, "getSize", 1, 4);
    }

    @Test
    public void equippedMobsCannotLoseTheirGearByMerging() throws Exception {
        set(MobConfig.class, config, "activeChecks", List.of("HAS_EQUIPMENT"));
        set(MobConfig.class, config, "weaponsArentEquipment", false);
        Mob target = mob(EntityType.ZOMBIE, 1);
        Mob source = mob(EntityType.ZOMBIE, 1);
        EntityEquipment equipment = proxy(EntityEquipment.class, (instance, method, arguments) -> {
            if (method.getName().equals("getItemInMainHand")) {
                return new ItemStack(Material.IRON_SWORD);
            }
            return null;
        });
        target.traits.put("getEquipment", equipment);
        source.traits.put("getEquipment", equipment);

        assertFalse(manager.mergeStack(target.entity, source.entity));
        assertTrue(source.valid);
        assertEquals(BigInteger.TWO, source.amount().add(target.amount()));
    }

    private void assertTraitMismatch(String check, EntityType type, String getter, Object firstValue, Object secondValue) throws Exception {
        set(MobConfig.class, config, "activeChecks", List.of(check));
        Mob first = mob(type, 1);
        Mob second = mob(type, 1);
        first.traits.put(getter, firstValue);
        second.traits.put(getter, secondValue);
        assertFalse(check, manager.isSimilar(first.entity, second.entity));
    }

    @Test
    public void failedSplitPreparationRemovesChildAndPreservesSourceAmount() throws Exception {
        Mob source = mob(EntityType.ZOMBIE, 10);
        StackedEntityManagerImpl rejecting = new StackedEntityManagerImpl() {
            @Override
            public StackedEntity createStack(LivingEntity entity, BigInteger amount) {
                throw new IllegalStateException("Rejected split initialization");
            }
        };
        set(StackedEntityManagerImpl.class, rejecting, "mobConfig", config);
        set(StackedEntityManagerImpl.class, rejecting, "spawnerConfig", createUnwiredFixture(SpawnerConfig.class));
        try {
            rejecting.takeAndSpawn(new StackedEntityImpl(source.entity), BigInteger.ONE, source.location);
            fail("Expected split preparation failure");
        } catch (IllegalStateException expected) {
            assertEquals("Rejected split initialization", expected.getMessage());
        }
        assertEquals(BigInteger.TEN, source.amount());
        assertTrue(source.valid);
        assertEquals(1, mobs.stream().filter(mob -> mob.valid).count());
    }

    @Test
    public void spawningEntityIsAbsorbedIntoExistingStack() {
        Mob target = mob(EntityType.ZOMBIE, 5);
        Mob spawning = mob(EntityType.ZOMBIE, 1);

        assertTrue(manager.tryPreStackSpawn(spawning.entity));
        assertEquals(BigInteger.valueOf(6), target.amount());
        assertEquals(1, mergeEvents);
    }

    @Test
    public void spawningEntityFailsWhenStackIsAtMax() throws Exception {
        set(MobConfig.class, config, "maxStackSize", 5);
        Mob target = mob(EntityType.ZOMBIE, 5);
        Mob spawning = mob(EntityType.ZOMBIE, 1);

        assertFalse(manager.tryPreStackSpawn(spawning.entity));
        assertEquals(BigInteger.valueOf(5), target.amount());
        assertEquals(0, mergeEvents);
    }

    @Test
    public void spawningEntityRespectsMinimumStackAmountWhenTargetIsUnstacked() throws Exception {
        set(MobConfig.class, config, "minimumStackAmount", 5);
        Mob target = mob(EntityType.ZOMBIE, 1);
        Mob spawning = mob(EntityType.ZOMBIE, 1);

        assertFalse(manager.tryPreStackSpawn(spawning.entity));
        assertEquals(BigInteger.ONE, target.amount());
        assertEquals(0, mergeEvents);
    }
}
