package io.github.neworangecatfish.oat.drawing;

/** Added to Minecraft's texture sprites: null for every sprite that is not an animated block texture. */
public interface SpriteHolder {
    SpriteUse oat$use();

    void oat$use(SpriteUse use);
}
