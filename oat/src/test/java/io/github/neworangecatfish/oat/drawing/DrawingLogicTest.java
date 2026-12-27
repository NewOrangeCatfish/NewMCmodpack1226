package io.github.neworangecatfish.oat.drawing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The pure rules of the drawing part. What they do to the picture is checked in a real client. */
class DrawingLogicTest {
    @Test
    void textureNobodyUsedRests() {
        assertFalse(new SpriteUse().animates(1));
    }

    @Test
    void terrainTextureMovesOnlyWhileInView() {
        SpriteUse water = new SpriteUse();
        SpriteUse.beginSection();
        water.touch();
        water.touch();
        SpriteUse[] section = SpriteUse.endSection();
        assertEquals(1, section.length);
        assertFalse(water.animates(100), "being in a mesh alone does not animate");
        water.inView(100);
        assertTrue(water.animates(100));
        assertTrue(water.animates(100 + SpriteUse.GRACE_TICKS));
        assertFalse(water.animates(101 + SpriteUse.GRACE_TICKS));
    }

    @Test
    void textureUsedOutsideTerrainAlwaysMoves() {
        SpriteUse lava = new SpriteUse();
        lava.touch();
        assertTrue(lava.animates(1_000_000));
    }

    @Test
    void oatsOwnLookAtAModelIsNoUse() {
        SpriteUse magma = new SpriteUse();
        assertEquals("seen", SpriteUse.quietly(() -> {
            magma.touch();
            return "seen";
        }));
        assertFalse(magma.animates(100));
        // also while a section is being built: what the section itself read is still noted
        SpriteUse lava = new SpriteUse();
        SpriteUse.beginSection();
        lava.touch();
        SpriteUse.quietly(() -> {
            magma.touch();
            return null;
        });
        assertEquals(1, SpriteUse.endSection().length);
        assertFalse(magma.animates(100));
    }

    @Test
    void sectionIsBuiltPerThread() throws InterruptedException {
        SpriteUse fire = new SpriteUse();
        SpriteUse.beginSection();
        Thread other = new Thread(fire::touch);
        other.start();
        other.join();
        assertEquals(0, SpriteUse.endSection().length);
        assertTrue(fire.animates(5), "read on a thread that builds no section: used elsewhere");
    }

    @Test
    void budgetStopsAtTheDeadlineButNeverBeforeTheMinimum() {
        RebuildBudget budget = new RebuildBudget(3);
        budget.start(1000, 10);
        assertTrue(budget.take(5000));
        assertTrue(budget.take(5000));
        assertTrue(budget.take(5000));
        assertFalse(budget.take(5000));
        budget.start(1000, 10);
        for (int i = 0; i < 50; i++) {
            assertTrue(budget.take(1009));
        }
        assertFalse(budget.take(1010));
        budget.start(1000, 0);
        for (int i = 0; i < 50; i++) {
            assertTrue(budget.take(Long.MAX_VALUE / 2));
        }
    }

    @Test
    void frameQueueWaitsForTheOldestFrame() {
        List<String> log = new ArrayList<>();
        int[] placed = {0};
        FrameQueue<Integer> queue = new FrameQueue<>(new FrameQueue.Marks<>() {
            @Override
            public Integer place() {
                return ++placed[0];
            }

            @Override
            public void await(Integer mark) {
                log.add("await " + mark);
            }

            @Override
            public void delete(Integer mark) {
                log.add("delete " + mark);
            }
        });
        for (int frame = 0; frame < 4; frame++) {
            queue.frameStart(2);
            queue.frameEnd(2);
        }
        assertEquals(List.of("await 1", "delete 1", "await 2", "delete 2"), log);
        assertEquals(2, queue.waiting());
        log.clear();
        queue.frameStart(0);
        assertEquals(List.of("delete 3", "delete 4"), log, "switching the limit off drops the marks without waiting");
        queue.frameEnd(0);
        assertEquals(0, queue.waiting());
    }
}
