package io.github.neworangecatfish.btcf.endgame.beacon;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.logic.BeaconRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * The 13 BTW beacon effects. The base block under the beacon decides the kind through the block tag
 * {@code btcf:beacon_base/<id>}, so other mods can add base blocks with a data pack.
 */
public enum BeaconKind {
    HASTE("haste", true, false, true),
    FORTUNE("fortune", true, false, true),
    TRUE_SIGHT("true_sight", false, false, true),
    NIGHT_VISION("night_vision", false, false, true),
    HELLFIRE("hellfire", false, false, true),
    MAGNETIC_POLE("magnetic_pole", false, false, false),
    SPAWN_ANCHOR("spawn_anchor", false, false, true),
    DECORATIVE("decorative", false, false, false),
    NAUSEA("nausea", false, false, true),
    ENDER_ANTENNA("ender_antenna", false, false, true),
    LOOTING("looting", true, false, true),
    COMPANION("companion", false, true, true),
    JUNGLE_REPEL("jungle_repel", false, false, true),
    /** Nightmare Mode: a pyramid of Blood Ingot blocks gives Strength, one of Refined Diamond blocks gives Speed (levels I to IV). */
    STRENGTH("strength", true, false, true),
    SPEED("speed", true, false, true);

    public final String id;
    public final boolean scalesWithLevel;
    public final boolean global;
    /** True when this effect is listed in the ambient list (all except magnetic pole and decorative). */
    public final boolean ambient;
    public final TagKey<Block> baseTag;

    BeaconKind(String id, boolean scales, boolean global, boolean ambient) {
        this.id = id;
        this.scalesWithLevel = scales;
        this.global = global;
        this.ambient = ambient;
        this.baseTag = TagKey.create(Registries.BLOCK, new ResourceLocation(BtcfInfo.MOD_ID, "beacon_base/" + id));
    }

    public ResourceLocation key() {
        return new ResourceLocation(BtcfInfo.MOD_ID, id);
    }

    /** Only the companion beacon runs without the 80 tick cooldown. */
    public boolean hasCooldown() {
        return this != COMPANION;
    }

    public int cooldownTicks() {
        return BeaconRules.DEFAULT_COOLDOWN_TICKS;
    }

    public int effectDuration() {
        return BeaconRules.DEFAULT_EFFECT_DURATION;
    }

    /** Every beacon but the decorative one is a magnetic point (BeaconEffect.onPowerChange in the base class). */
    public boolean isMagnetic() {
        return this != DECORATIVE;
    }

    /** True when the magnetic field of this beacon is twice its level (iron and steel beacons). */
    public boolean doubledMagneticField() {
        return this == SPAWN_ANCHOR || this == MAGNETIC_POLE;
    }

    public static BeaconKind byId(String id) {
        for (BeaconKind k : values()) if (k.id.equals(id)) return k;
        return null;
    }
}
