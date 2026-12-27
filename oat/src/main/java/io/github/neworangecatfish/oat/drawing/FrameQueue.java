package io.github.neworangecatfish.oat.drawing;

import java.util.ArrayDeque;

/**
 * Keeps the processor from preparing more than a set number of frames that the graphics card has not finished. No
 * Minecraft classes: the graphics card's "tell me when you are done" marks come in through {@link Marks}.
 */
public final class FrameQueue<M> {
    public interface Marks<M> {
        /** A mark after everything drawn so far. */
        M place();

        /** Returns when the graphics card has passed the mark (or after a time limit of the implementation). */
        void await(M mark);

        void delete(M mark);
    }

    private final Marks<M> marks;
    private final ArrayDeque<M> waiting = new ArrayDeque<>();

    public FrameQueue(Marks<M> marks) {
        this.marks = marks;
    }

    /** Before a frame is drawn. {@code limit} is the number of frames that may be under way, this one included; 0 = no limit. */
    public void frameStart(int limit) {
        while (!waiting.isEmpty() && (limit <= 0 || waiting.size() >= limit)) {
            M mark = waiting.poll();
            if (limit > 0) {
                marks.await(mark);
            }
            marks.delete(mark);
        }
    }

    /** After a frame's drawing commands have been given. */
    public void frameEnd(int limit) {
        if (limit > 0) {
            waiting.add(marks.place());
        }
    }

    public int waiting() {
        return waiting.size();
    }
}
