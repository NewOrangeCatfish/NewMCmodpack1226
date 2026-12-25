package io.github.neworangecatfish.btcf.core.difficulty;

/**
 * The difficulty parameters a client needs to predict what the server will do (mining speed, placing in mid-air).
 * The server reads its own mode; the client uses the last snapshot it was sent. Pure Java.
 */
public record ModeSnapshot(float noToolHardness, float stoneToolSpeed, boolean placeInAir) {
    public static final ModeSnapshot STANDARD = new ModeSnapshot(1f, 1f, false);

    private static volatile ModeSnapshot client = STANDARD;

    public static ModeSnapshot client() {
        return client;
    }

    public static void setClient(ModeSnapshot snapshot) {
        client = snapshot;
    }

    public static ModeSnapshot of(DifficultyMode mode) {
        return new ModeSnapshot((float) mode.getDouble("NoToolBlockHardnessMultiplier"),
                (float) mode.getDouble("StoneToolSpeedMultiplier"), mode.getBool("CanPlaceBlocksInAir"));
    }
}
