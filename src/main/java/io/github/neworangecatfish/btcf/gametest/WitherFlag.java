package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * A real Wither joining the level marks the world as having had one, which moves the hardcore spawn point thousands of
 * blocks out for every later test. A test that adds a Wither takes this first and closes it when done.
 */
final class WitherFlag implements AutoCloseable {
    private final WorldProgressData data;
    private final boolean before;

    WitherFlag(GameTestHelper h) {
        this.data = WorldProgressData.get(h.getLevel().getServer());
        this.before = data.witherSummoned;
    }

    @Override
    public void close() {
        data.witherSummoned = before;
        data.setDirty();
    }
}
