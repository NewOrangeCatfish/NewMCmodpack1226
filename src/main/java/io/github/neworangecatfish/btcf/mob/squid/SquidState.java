package io.github.neworangecatfish.btcf.mob.squid;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Per squid runtime state of the BTW squid behaviours (not saved, except the possessed flag which lives in the entity's persistent data). */
public final class SquidState {
    public static final String POSSESSED_TAG = "btcf_possessed";

    public LivingEntity target;
    public int tentacleCooldown = SquidRules.TENTACLE_COOLDOWN;
    public int tentacleTick = -1;
    public Vec3 tentacleTip = Vec3.ZERO;
    public int headCrabCounter = SquidRules.HEAD_CRAB_DELAY;
    public net.minecraft.world.entity.Entity noReCrab;
    public int reCrabCountdown;
    public int leapCountdown;
    public int leapPropulsion;
    public float ghastRoll = 1.0F;
    /** Nightmare Mode: tentacles the squid had parried lately, and ticks it has ridden a head. */
    public int recentParries;
    public int onHeadTicks;
}
