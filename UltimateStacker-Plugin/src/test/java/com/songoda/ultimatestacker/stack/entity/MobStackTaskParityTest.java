package com.songoda.ultimatestacker.stack.entity;

import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.event.entity.MobStackEvent;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.stack.entity.task.MobStackTask;
import org.bukkit.entity.EntityType;
import org.bukkit.event.Listener;
import org.bukkit.event.EventPriority;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Before;
import org.junit.Test;

import java.math.BigInteger;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static com.songoda.ultimatestacker.fixture.UnwiredFixture.createUnwiredFixture;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MobStackTaskParityTest extends MobStackTestSupport {

    private final MobStackTask task = createUnwiredFixture(MobStackTask.class);

    @Before
    public void initializeTask() throws Exception {
        set(MobConfig.class, config, "babyGrowSplitEnabled", false);
        set(MobConfig.class, config, "breedSplitTrackStackCooldowns", false);
        set(MobStackTask.class, task, "mobConfig", config);
        set(MobStackTask.class, task, "stackedEntityManager", manager);
    }

    @Test
    public void isolatedMobsAreRetriedAfterTheyMoveTogether() {
        Mob first = mob(EntityType.ZOMBIE, 1);
        Mob second = mob(EntityType.ZOMBIE, 1);
        second.location.add(50, 0, 0);
        task.processEntity(first.entity);
        task.processEntity(second.entity);
        assertEquals(0, mergeEvents);

        worldTime += 3;
        second.location = first.location.clone();
        task.processEntity(first.entity);

        assertEquals(1, mobs.stream().filter(mob -> mob.valid).count());
        assertEquals(BigInteger.TWO, totalAmount());
    }

    @Test
    public void oneVisitAggregatesWholeCrowdAtConfiguredMinimum() throws Exception {
        set(MobConfig.class, config, "minimumStackAmount", 5);
        for (int index = 0; index < 5; index++) {
            mob(EntityType.ZOMBIE, 1);
        }

        task.processEntity(mobs.get(0).entity);

        assertEquals(1, mobs.stream().filter(mob -> mob.valid).count());
        assertEquals(BigInteger.valueOf(5), totalAmount());
        assertEquals(1, nearbyQueries);
    }

    @Test
    public void crowdBelowMinimumIsNeverPartiallyConsumed() throws Exception {
        set(MobConfig.class, config, "minimumStackAmount", 5);
        for (int index = 0; index < 4; index++) {
            mob(EntityType.ZOMBIE, 1);
        }

        task.processEntity(mobs.get(0).entity);

        assertEquals(0, mergeEvents);
        assertEquals(4, mobs.stream().filter(mob -> mob.valid).count());
        assertEquals(BigInteger.valueOf(4), totalAmount());
    }

    @Test
    public void oldestSurvivorAbsorbsAllCandidatesInOneVisit() {
        Mob first = mob(EntityType.ZOMBIE, 1);
        mob(EntityType.ZOMBIE, 1);
        Mob oldest = mob(EntityType.ZOMBIE, 1);
        oldest.ticks = 500;

        task.processEntity(first.entity);

        assertTrue(oldest.valid);
        assertEquals(BigInteger.valueOf(3), oldest.amount());
        assertEquals(1, mobs.stream().filter(mob -> mob.valid).count());
    }

    @Test
    public void disabledModuleDoesNotQueryCandidatesOrMutateAmounts() throws Exception {
        set(MobConfig.class, config, "enabled", false);
        Mob first = mob(EntityType.ZOMBIE, 1);
        mob(EntityType.ZOMBIE, 1);

        task.processEntity(first.entity);

        assertEquals(0, nearbyQueries);
        assertEquals(0, mergeEvents);
        assertEquals(BigInteger.TWO, totalAmount());
    }

    @Test
    public void overstackSplitConservesAmountWithoutCreatingZeroSizedStacks() throws Exception {
        set(MobConfig.class, config, "maxStackSize", 10);
        Mob first = mob(EntityType.ZOMBIE, 30);

        task.processEntity(first.entity);

        assertEquals(BigInteger.valueOf(30), totalAmount());
        assertEquals(3, mobs.stream().filter(mob -> mob.valid).count());
        assertTrue(mobs.stream().allMatch(mob -> mob.amount().equals(BigInteger.TEN)));
    }

    @Test
    public void enormousOverstackBoundsEntityCreationAndPreservesRemainder() throws Exception {
        set(MobConfig.class, config, "maxStackSize", 10);
        BigInteger amount = BigInteger.TEN.pow(40);
        Mob first = mob(EntityType.ZOMBIE, amount);

        task.processEntity(first.entity);

        assertEquals(17, mobs.size());
        assertEquals(amount, totalAmount());
    }

    @Test
    public void overstackSplitPreservesBabyAndAiTraits() throws Exception {
        set(MobConfig.class, config, "maxStackSize", 10);
        Mob first = mob(EntityType.ZOMBIE, 30);
        first.traits.put("hasAI", false);
        first.traits.put("isBaby", true);

        task.processEntity(first.entity);

        assertEquals(3, mobs.size());
        assertTrue(mobs.stream().allMatch(mob -> !mob.entity.hasAI()));
        assertTrue(mobs.stream().allMatch(mob -> Boolean.TRUE.equals(mob.traits.get("isBaby"))));
    }

    @Test
    public void denseHundredMobCrowdUsesOneSearchAndOneSurvivorAmountWrite() {
        for (int index = 0; index < 100; index++) {
            mob(EntityType.ZOMBIE, 1);
        }

        task.processEntities(mobs.stream().map(mob -> mob.entity).toList());

        assertEquals(BigInteger.valueOf(100), totalAmount());
        assertEquals(1, mobs.stream().filter(mob -> mob.valid).count());
        assertEquals(1, nearbyQueries);
        assertEquals(1, mobs.stream().mapToInt(mob -> mob.amountWrites).sum());
    }

    @Test
    public void frozenDaylightDoesNotSuppressRetriesInLaterPasses() {
        Mob first = mob(EntityType.ZOMBIE, 1);
        Mob second = mob(EntityType.ZOMBIE, 1);
        second.location.add(50, 0, 0);
        task.processEntities(List.of(first.entity, second.entity));

        second.location = first.location.clone();
        task.processEntities(List.of(first.entity, second.entity));

        assertEquals(BigInteger.TWO, totalAmount());
        assertEquals(1, mobs.stream().filter(mob -> mob.valid).count());
    }

    @Test
    public void batchEventMutationAbortsWithoutConsumingAnyCandidate() {
        Mob first = mob(EntityType.ZOMBIE, 1);
        Mob changed = mob(EntityType.ZOMBIE, 1);
        mob(EntityType.ZOMBIE, 1);
        onMerge = event -> changed.data.put(Keys.STACK_AMOUNT, "7");

        task.processEntity(first.entity);

        assertEquals(3, mobs.stream().filter(mob -> mob.valid).count());
        assertEquals(BigInteger.valueOf(9), totalAmount());
    }

    @Test
    public void registeredMergeListenersKeepPairwiseEvents() {
        Listener listener = new Listener() { };
        MobStackEvent.getHandlerList().register(new RegisteredListener(listener, (owner, event) -> { },
                EventPriority.NORMAL, UltimateStacker.getInstance(), false));
        try {
            mob(EntityType.ZOMBIE, 1);
            mob(EntityType.ZOMBIE, 1);
            mob(EntityType.ZOMBIE, 1);

            task.processEntities(mobs.stream().map(mob -> mob.entity).toList());

            assertEquals(2, mergeEvents);
            assertEquals(BigInteger.valueOf(3), totalAmount());
            assertEquals(1, mobs.stream().filter(mob -> mob.valid).count());
        } finally {
            MobStackEvent.getHandlerList().unregister(listener);
        }
    }

    @Test
    public void legacyDefaultCapacityCompletesHundredMobCrowdInOnePass() throws Exception {
        YamlConfiguration legacy = new YamlConfiguration();
        try (var reader = new InputStreamReader(getClass().getResourceAsStream("/legacy-config/stacking-defaults.yml"), StandardCharsets.UTF_8)) {
            legacy.load(reader);
        }
        set(MobConfig.class, config, "maxStackSize", legacy.getInt("Entities.Max Stack Size"));
        set(MobConfig.class, config, "minimumStackAmount", legacy.getInt("Entities.Min Stack Amount"));
        set(MobConfig.class, config, "mergeRadius", legacy.getDouble("Entities.Search Radius") / 2.0);
        for (int index = 0; index < 100; index++) {
            mob(EntityType.ZOMBIE, 1);
        }

        task.processEntities(mobs.stream().map(mob -> mob.entity).toList());

        assertEquals(BigInteger.valueOf(100), totalAmount());
        assertEquals(7, mobs.stream().filter(mob -> mob.valid).count());
        assertEquals(7, nearbyQueries);
        assertEquals(7, mobs.stream().mapToInt(mob -> mob.amountWrites).sum());
    }

    private BigInteger totalAmount() {
        return mobs.stream().filter(mob -> mob.valid).map(Mob::amount).reduce(BigInteger.ZERO, BigInteger::add);
    }
}
