package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.btcf.core.diag.StallWatch;
import org.junit.jupiter.api.Test;

class StallWatchTest {
    @Test
    void reportsALongTickOnceAndSaysHowLongItTook() {
        StallWatch w = new StallWatch(100);
        assertFalse(w.shouldReport(1000), "no tick is running");
        w.tickStarted(1000);
        assertFalse(w.shouldReport(1099));
        assertTrue(w.shouldReport(1100));
        assertFalse(w.shouldReport(1500), "one report a tick");
        assertEquals(700, w.tickEnded(1700));
        assertFalse(w.shouldReport(9000), "a finished tick is not stuck, however long ago");
    }

    @Test
    void aShortTickIsNotReported() {
        StallWatch w = new StallWatch(100);
        w.tickStarted(0);
        assertEquals(0, w.tickEnded(50));
        w.tickStarted(60);
        assertTrue(w.shouldReport(200), "the next tick is watched afresh");
    }
}
