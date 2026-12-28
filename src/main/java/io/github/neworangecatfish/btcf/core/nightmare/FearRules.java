package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Nightmare Mode's fear: a number from 0 to 1 that darkens the edges of the screen (EntityPlayerMixin and GuiIngameMixin of Nightmare Mode
 * CE 1.1.6, MIT). The client keeps it; the server only pushes it up. It rises in the dark underground, in gloom, at night, on a Blood Moon
 * and with less than half of the health, and fades a little every frame.
 */
public final class FearRules {
    private FearRules() {}

    /** The Wither is after you (Nightmare's buffed one). */
    public static final float WITHER = 0.3f;
    /** The Wither is after you (an ordinary one). */
    public static final float WITHER_PLAIN = 0.15f;
    /** The first Nether portal is lit, before the hardmode. */
    public static final float PORTAL = 1.0f;
    /** The awakened Wither is after you (Underworld). */
    public static final float AWAKENED_WITHER = 0.6f;
    /** One life-stealing skull that gets through, and how far skulls can push it. */
    public static final float SKULL = 0.12f;
    public static final float SKULL_CAP = 0.9f;

    /**
     * One update, made every 2 ticks. Unlike the source, the gloom and night lines only push fear up: there they read
     * {@code min(fear + step, cap)}, which also cuts a higher fear (a Blood Moon's 0.5) down to the cap.
     *
     * @param brightness the light where the player stands, 0 to 1
     */
    public static float update(float fear, boolean bloodMoon, boolean overworld, float brightness, double y, boolean gloom,
            boolean night, float health, float maxHealth) {
        float lightModifier = Math.max(1 - Math.min(brightness * 2, 1), 0.5f);
        float next = fear;
        if (bloodMoon) {
            next = Math.max(0.5f, next);
        } else if (overworld) {
            if (y < 24) {
                next = Math.max(0.25f * lightModifier, next);
            } else if (y < 48) {
                next = Math.max(0.2f * lightModifier, next);
            } else if (y < 60) {
                next = Math.max(0.1f * lightModifier, next);
            }
        }
        if (gloom) {
            next = add(next, 0.05f, 0.8f);
        }
        if (night) {
            next = add(next, 0.01f, 0.1f);
        }
        float half = maxHealth / 2;
        if (health < half) {
            next = Math.max(0.07f * (half - health), next);
        }
        return Math.min(next, 1.0f);
    }

    /** Raises fear by a step, but not past the cap; a fear already above the cap stays. */
    public static float add(float fear, float step, float cap) {
        return Math.max(fear, Math.min(fear + step, cap));
    }

    /** The fading made once per drawn frame. */
    public static float fade(float fear) {
        if (Math.abs(fear) <= 0.001f) {
            return 0;
        }
        float rate = fear > 0.5f ? 0.0015f : 0.005f;
        return fear - fear * rate;
    }

    /** How dark the screen edges want to be, 0 to 1. */
    public static float vignetteTarget(float fear, float brightness, long gameTime) {
        float vanilla = clamp(1 - brightness);
        float blink = fear > 0.2f ? (float) ((Math.sin(gameTime * 0.08) + 1.0) * 0.1) : 0;
        float target = 0.4f + vanilla * 0.2f + fear * 0.5f + blink;
        if (brightness >= 1.0f || fear == 0) {
            target = Math.max(target / 2, 0.2f);
        }
        return clamp(target);
    }

    /** The drawn darkness following its target; faster while afraid. */
    public static float smooth(float current, float target, float fear, float seconds) {
        float speed = fear > 0.2f ? 8.0f : 2.0f;
        return current + (target - current) * (float) (1.0 - Math.exp(-speed * Math.max(0, seconds)));
    }

    private static float clamp(float v) {
        return v < 0 ? 0 : Math.min(v, 1);
    }
}
