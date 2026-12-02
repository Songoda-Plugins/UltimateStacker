package com.songoda.ultimatestacker.stack.block;

import com.songoda.ultimatestacker.config.BlockConfig;
import net.vortexdevelopment.vinject.config.ConfigurationValueConverter;
import net.vortexdevelopment.vinject.config.yaml.YamlConfig;
import org.junit.Test;

import java.math.BigInteger;

import static com.songoda.ultimatestacker.fixture.UnwiredFixture.createUnwiredFixture;
import static org.junit.Assert.assertEquals;

public class StackedBlockBreakModeTest {

    @Test
    public void reloadAcceptsDropOneAndLimitsRemovalToOneBlock() throws Exception {
        YamlConfig yaml = YamlConfig.load("Modules:\n  Blocks:\n    Sneak Break Behavior: DROP_ONE\n    Max Removable: 64\n");
        BlockConfig config = createUnwiredFixture(BlockConfig.class);
        ConfigurationValueConverter converter = new ConfigurationValueConverter(type -> type.getDeclaredConstructor().newInstance());

        converter.mapToInstance(yaml, config, BlockConfig.class, "");

        assertEquals(StackedBlockBreakMode.DROP_ONE, config.getSneakBreakBehavior());
        assertEquals(BigInteger.ONE, StackedBlockDropHandler.getRemovableAmount(
                BigInteger.valueOf(128), config.getMaxRemovable(), config.getSneakBreakBehavior()));
    }

    @Test
    public void dropOneRemovesOneWithNoLimitOrOnlyOneBlockRemaining() {
        assertEquals(BigInteger.ONE, StackedBlockDropHandler.getRemovableAmount(BigInteger.valueOf(128), 0, StackedBlockBreakMode.DROP_ONE));
        assertEquals(BigInteger.ONE, StackedBlockDropHandler.getRemovableAmount(BigInteger.valueOf(128), -1, StackedBlockBreakMode.DROP_ONE));
        assertEquals(BigInteger.ONE, StackedBlockDropHandler.getRemovableAmount(BigInteger.ONE, 64, StackedBlockBreakMode.DROP_ONE));
    }

    @Test
    public void bulkModesKeepTheirRemovalLimit() {
        for (StackedBlockBreakMode mode : new StackedBlockBreakMode[]{StackedBlockBreakMode.DROP_ALL, StackedBlockBreakMode.FILL_INVENTORY, StackedBlockBreakMode.DIRECT_GIVE}) {
            assertEquals(BigInteger.valueOf(64), StackedBlockDropHandler.getRemovableAmount(BigInteger.valueOf(128), 64, mode));
            assertEquals(BigInteger.valueOf(12), StackedBlockDropHandler.getRemovableAmount(BigInteger.valueOf(12), 64, mode));
            assertEquals(BigInteger.valueOf(128), StackedBlockDropHandler.getRemovableAmount(BigInteger.valueOf(128), 0, mode));
            assertEquals(BigInteger.valueOf(128), StackedBlockDropHandler.getRemovableAmount(BigInteger.valueOf(128), -1, mode));
        }
    }
}
