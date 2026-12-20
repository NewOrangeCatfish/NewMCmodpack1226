package io.github.neworangecatfish.btcf.nightmare.glitch;

/**
 * Timeline of the harmless Glitch Creeper scare. The player is never disconnected and loses no health: the client only draws
 * a garbled screen, then a fake "Connection Lost" panel that fades out on its own. Pure Java, unit tested.
 */
public final class GlitchEffect {
    private GlitchEffect() {}

    public enum Phase { GARBLE, FAKE_DISCONNECT, FADE, DONE }

    /** Ticks of screen garble (2 seconds). */
    public static final int GARBLE_TICKS = 40;
    /** Ticks of the fake disconnect panel (2 seconds). */
    public static final int DISCONNECT_TICKS = 40;
    /** Ticks the panel fades out (1 second). */
    public static final int FADE_TICKS = 20;
    public static final int TOTAL_TICKS = GARBLE_TICKS + DISCONNECT_TICKS + FADE_TICKS;

    public static Phase phase(int age) {
        if (age < 0 || age >= TOTAL_TICKS) {
            return Phase.DONE;
        }
        if (age < GARBLE_TICKS) {
            return Phase.GARBLE;
        }
        if (age < GARBLE_TICKS + DISCONNECT_TICKS) {
            return Phase.FAKE_DISCONNECT;
        }
        return Phase.FADE;
    }

    /** Opacity 0..1 of the fake disconnect panel at this age (1 while shown, falling to 0 during the fade, 0 elsewhere). */
    public static float panelAlpha(int age) {
        return switch (phase(age)) {
            case FAKE_DISCONNECT -> 1.0F;
            case FADE -> 1.0F - (age - GARBLE_TICKS - DISCONNECT_TICKS) / (float) FADE_TICKS;
            default -> 0.0F;
        };
    }

    /** Health of a Glitch Creeper: 16 plus 2 per world stage (Nightmare Mode numbers). */
    public static double health(int stage) {
        return 16.0 + 2.0 * stage;
    }

    /** One in this many natural spawn attempts passes (Nightmare Mode: nextInt(10) == 0). */
    public static final int SPAWN_ODDS = 10;
    /** Fuse in ticks (Nightmare Mode: 80, the longest of the variants). */
    public static final int FUSE = 80;
}
