package com.songoda.ultimatestacker.stack.item;

import org.junit.Test;

import java.math.BigInteger;

import static org.junit.Assert.assertEquals;

public class ItemFeatureParityTest {

    @Test
    public void itemMaximumOverridesGlobalAndCannotExceedIt() {
        assertEquals(128, StackedItemManagerImpl.resolveMaximumStackSize(512, 128));
        assertEquals(512, StackedItemManagerImpl.resolveMaximumStackSize(512, 1024));
    }

    @Test
    public void unsetItemMaximumUsesGlobalLimit() {
        assertEquals(512, StackedItemManagerImpl.resolveMaximumStackSize(512, -1));
        assertEquals(512, StackedItemManagerImpl.resolveMaximumStackSize(512, 0));
    }

    @Test
    public void legacyOptionalNameSegmentIsHiddenForSingleItem() {
        assertEquals("<white>Diamond ", ItemNameFormatter.applyOptionalStackSize(
                "<white>Diamond [<gold><amount>x]", BigInteger.ONE, false));
    }

    @Test
    public void legacyOptionalNameSegmentIsShownForStack() {
        assertEquals("<white>Diamond <gold><amount>x", ItemNameFormatter.applyOptionalStackSize(
                "<white>Diamond [<gold><amount>x]", BigInteger.TWO, false));
    }
}
