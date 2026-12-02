package com.songoda.ultimatestacker.stack.entity;

import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.stack.entity.merge.MobStackCandidates;
import org.bukkit.entity.EntityType;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class MobStackCandidateParityTest extends MobStackTestSupport {

    @Test
    public void normalSearchUsesNativeQueryWithoutReadingChunkArrays() {
        Mob first = mob(EntityType.ZOMBIE, 1);
        mob(EntityType.ZOMBIE, 1);

        assertEquals(1, MobStackCandidates.around(first.entity, config).size());
        assertEquals(1, nearbyQueries);
        assertEquals(0, chunkEntityReads);
    }

    @Test
    public void migratedWholeChunkRadiusPreservesLegacyBlockExtent() throws Exception {
        set(MobConfig.class, config, "stackWholeChunk", true);
        set(MobConfig.class, config, "stackWholeChunkRadiusUnit", "BLOCKS");
        set(MobConfig.class, config, "stackWholeChunkRadius", 1);
        Mob first = mob(EntityType.ZOMBIE, 1);

        MobStackCandidates.around(first.entity, config);

        assertEquals(1, chunkEntityReads);
    }

    @Test
    public void explicitModernChunkRadiusKeepsItsChunkMeaning() throws Exception {
        set(MobConfig.class, config, "stackWholeChunk", true);
        set(MobConfig.class, config, "stackWholeChunkRadiusUnit", "CHUNKS");
        set(MobConfig.class, config, "stackWholeChunkRadius", 1);

        MobStackCandidates.around(mob(EntityType.ZOMBIE, 1).entity, config);

        assertEquals(9, chunkEntityReads);
    }

    @Test
    public void migratedLargeRadiusUsesLegacyPerimeterAndCenter() throws Exception {
        set(MobConfig.class, config, "stackWholeChunk", true);
        set(MobConfig.class, config, "stackWholeChunkRadiusUnit", "BLOCKS");
        set(MobConfig.class, config, "stackWholeChunkRadius", 32);

        MobStackCandidates.around(mob(EntityType.ZOMBIE, 1).entity, config);

        assertEquals(17, chunkEntityReads);
    }
}
