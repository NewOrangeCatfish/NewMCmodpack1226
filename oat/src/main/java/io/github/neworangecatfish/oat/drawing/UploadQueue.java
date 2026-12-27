package io.github.neworangecatfish.oat.drawing;

/** Added to the chunk builder: hands finished meshes to the graphics card until the frame's time is used up. */
public interface UploadQueue {
    /** Returns how many finished pieces are left for later frames. */
    int oat$upload(RebuildBudget budget);
}
