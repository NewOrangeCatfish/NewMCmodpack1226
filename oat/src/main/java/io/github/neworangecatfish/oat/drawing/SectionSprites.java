package io.github.neworangecatfish.oat.drawing;

/**
 * Added to the "which sides of this chunk section see each other" record that Minecraft builds together with each section's
 * mesh, so the list of animated textures in that mesh travels with it.
 */
public interface SectionSprites {
    SpriteUse[] oat$sprites();

    void oat$sprites(SpriteUse[] sprites);
}
