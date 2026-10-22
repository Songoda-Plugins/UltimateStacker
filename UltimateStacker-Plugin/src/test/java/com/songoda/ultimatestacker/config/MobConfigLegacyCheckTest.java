package com.songoda.ultimatestacker.config;

import org.junit.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.Assert.assertTrue;

public class MobConfigLegacyCheckTest {

    private static void set(MobConfig config, String fieldName, Object value) throws Exception {
        Field field = MobConfig.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(config, value);
    }

    @Test
    public void mapsLegacyStackCheckNamesToCurrentChecks() throws Exception {
        MobConfig config = new MobConfig();
        set(config, "activeChecks", List.of("IS_TAMED", "ANIMAL_OWNER", "SHEEP_COLOR", "HORSE_STYLE", "AGE"));

        config.init();

        assertTrue(config.getActiveChecks().containsAll(List.of("TAMED", "COLOR", "VARIANT", "AGE")));
    }

    @Test
    public void acceptsLegacySplitCheckNamesCaseInsensitively() throws Exception {
        MobConfig config = new MobConfig();
        set(config, "splitChecks", List.of("SHEEP_SHEAR", "MUSHROOM_SHEAR", "SNOWMAN_DERP"));

        config.init();

        assertTrue(config.isSplitCheckEnabled("sheep_shear"));
        assertTrue(config.isSplitCheckEnabled("Mushroom Shear"));
        assertTrue(config.isSplitCheckEnabled("snowman derp"));
    }
}
