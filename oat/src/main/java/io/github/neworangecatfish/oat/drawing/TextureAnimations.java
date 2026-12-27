package io.github.neworangecatfish.oat.drawing;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** Animates only the block textures somebody can see. Render thread only, apart from {@link SpriteUse#touch}. */
public final class TextureAnimations {
    private static int tick;
    private static int moving;
    private static int still;
    private static int lastMoving;
    private static int lastStill;

    private TextureAnimations() {}

    /** Starts one animation tick of the block textures and returns its number. */
    public static int nextTick() {
        lastMoving = moving;
        lastStill = still;
        moving = 0;
        still = 0;
        return ++tick;
    }

    /** Stands in for one sprite's own animation ticker. */
    public static TextureAtlasSprite.Ticker onlyWhenUsed(TextureAtlasSprite sprite, TextureAtlasSprite.Ticker original) {
        if (original == null) {
            return null;
        }
        SpriteUse use = new SpriteUse();
        ((SpriteHolder) sprite).oat$use(use);
        return new TextureAtlasSprite.Ticker() {
            @Override
            public void tickAndUpload() {
                if (use.animates(tick)) {
                    moving++;
                    original.tickAndUpload();
                } else {
                    still++;
                }
            }

            @Override
            public void close() {
                original.close();
            }
        };
    }

    /** Animated block textures that moved and that stood still in the last whole tick. */
    public static int lastMoving() {
        return lastMoving;
    }

    public static int lastStill() {
        return lastStill;
    }
}
