package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.nightmare.MobRemainders;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.nightmare.HellEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.NightmareToggles;
import io.github.neworangecatfish.btcf.nightmare.glitch.GlitchCreeper;
import io.github.neworangecatfish.btcf.nightmare.glitch.GlitchMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Crash audit of every creeper on dev (owner asked 2026-12-20): each variant is spawned, ignited and ticked to its blast across
 * world stages, Blood Moon, eclipse, Hell and Cancer Mode; saved and loaded; hurt with every kind of damage; sheared; killed.
 * Any exception fails the test, and a combination that throws is named in the message. Own batch so the shared Nightmare switches
 * stay out of other tests.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class CreeperStressGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);
    private static final String BATCH = "creeperStress";

    /** Every creeper type on dev (the vanilla one included). */
    private static List<Supplier<EntityType<? extends Creeper>>> types() {
        List<Supplier<EntityType<? extends Creeper>>> list = new ArrayList<>();
        list.add(() -> EntityType.CREEPER);
        list.add(() -> BtcfMobs.FIRE_CREEPER.get());
        list.add(() -> BtcfMobs.NITRO_CREEPER.get());
        list.add(() -> BtcfMobs.OBSIDIAN_CREEPER.get());
        list.add(() -> BtcfMobs.LIGHTNING_CREEPER.get());
        list.add(() -> BtcfMobs.GEL_CREEPER.get());
        list.add(() -> BtcfMobs.DUNG_CREEPER.get());
        list.add(() -> BtcfMobs.VOID_CREEPER.get());
        list.add(() -> GlitchMobs.GLITCH_CREEPER.get());
        return list;
    }

    private static void off() {
        NightmareState.forceEnabled(null);
        NightmareState.forceMoreVariants(null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
        NightmareToggles.forceModes(null, null, null);
        HellEvents.swapEnabled = true;
    }

    private static <E extends Creeper> E spawn(GameTestHelper h, EntityType<E> type) {
        return h.spawnWithNoFreeWill(type, POS);
    }

    private static Player player(GameTestHelper h, double x) {
        Player p = h.makeMockPlayer();
        p.getAbilities().invulnerable = true;
        Vec3 at = h.absoluteVec(new Vec3(x, 1.0, 1.5));
        p.setPos(at.x, at.y, at.z);
        return p;
    }

    /** Runs the body with the mob griefing rule off (so blasts do not eat the test box) and restores it. */
    private static void withoutGriefing(GameTestHelper h, Runnable body) {
        var level = h.getLevel();
        GameRules.BooleanValue rule = level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean before = rule.get();
        rule.set(false, level.getServer());
        try {
            body.run();
        } finally {
            rule.set(before, level.getServer());
            off();
        }
    }

    private static void clear(GameTestHelper h) {
        for (Entity e : h.getLevel().getEntities((Entity) null, new AABB(h.absolutePos(POS)).inflate(24), x -> !(x instanceof Player))) {
            e.discard();
        }
    }

    /** One creeper from spawn to blast. Returns an error text or null. */
    private static String lifeCycle(GameTestHelper h, EntityType<? extends Creeper> type, String label) {
        try {
            Creeper c = spawn(h, type);
            if (c instanceof GlitchCreeper g) {
                g.sink = (p, seed) -> {};
            }
            Player p = player(h, 4.5);
            c.setTarget(p);
            c.ignite();
            int guard = 0;
            boolean outlived = false;
            while (!c.isRemoved() && !outlived && guard++ < 200) {
                c.tick();
                // an eclipsed plain creeper lives through its blast and arms a shorter fuse (MobRemainders.survivesBlast)
                outlived = NightmareMobs.isEclipsed(c)
                        && ((io.github.neworangecatfish.btcf.mixin.CreeperAccessor) c).btcf$getMaxSwell() == MobRemainders.SECOND_FUSE;
            }
            if (!c.isRemoved() && !outlived) {
                return label + ": did not blow up in 200 ticks";
            }
            return null;
        } catch (Throwable t) {
            return label + ": " + t;
        } finally {
            clear(h);
        }
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 600)
    public static void everyCreeperBlowsUpAtEveryStage(GameTestHelper h) {
        List<String> errors = new ArrayList<>();
        withoutGriefing(h, () -> {
            NightmareState.forceEnabled(true);
            NightmareState.forceMoreVariants(true);
            for (NightmareStage stage : NightmareStage.values()) {
                for (boolean blood : new boolean[] {false, true}) {
                    NightmareState.force(stage, blood, false);
                    for (var t : types()) {
                        String err = lifeCycle(h, t.get(), t.get().toShortString() + " " + stage + (blood ? " blood" : ""));
                        if (err != null) {
                            errors.add(err);
                        }
                    }
                }
            }
        });
        h.assertTrue(errors.isEmpty(), String.join(" | ", errors));
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 600)
    public static void everyCreeperBlowsUpInEclipseHellAndCancer(GameTestHelper h) {
        List<String> errors = new ArrayList<>();
        withoutGriefing(h, () -> {
            NightmareState.forceEnabled(true);
            NightmareState.forceMoreVariants(true);
            NightmareToggles.forceModes(true, true, true);
            for (boolean hell : new boolean[] {false, true}) {
                NightmareState.force(NightmareStage.POST_DRAGON, true, true);
                NightmareState.forceHell(hell);
                for (var t : types()) {
                    String err = lifeCycle(h, t.get(), t.get().toShortString() + " eclipse+blood+nite+cancer+horde" + (hell ? "+hell" : ""));
                    if (err != null) {
                        errors.add(err);
                    }
                }
            }
        });
        h.assertTrue(errors.isEmpty(), String.join(" | ", errors));
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void everyCreeperSurvivesSaveAndLoad(GameTestHelper h) {
        List<String> errors = new ArrayList<>();
        withoutGriefing(h, () -> {
            NightmareState.forceEnabled(true);
            NightmareState.forceMoreVariants(true);
            NightmareState.force(NightmareStage.POST_WITHER, true, false);
            for (var t : types()) {
                try {
                    Creeper c = spawn(h, t.get());
                    c.ignite();
                    for (int i = 0; i < 10; i++) {
                        c.tick();
                    }
                    CompoundTag tag = new CompoundTag();
                    boolean saved = c.save(tag);
                    Entity back = EntityType.loadEntityRecursive(tag, h.getLevel(), e -> e);
                    if (!saved || !(back instanceof Creeper copy)) {
                        errors.add(t.get().toShortString() + ": save/load gave " + back);
                    } else {
                        int a = ((io.github.neworangecatfish.btcf.mixin.CreeperAccessor) c).btcf$getMaxSwell();
                        int b = ((io.github.neworangecatfish.btcf.mixin.CreeperAccessor) copy).btcf$getMaxSwell();
                        if (a != b) {
                            errors.add(t.get().toShortString() + ": fuse changed over save/load " + a + " -> " + b);
                        }
                        h.getLevel().addFreshEntity(copy);
                        copy.tick();
                    }
                } catch (Throwable ex) {
                    errors.add(t.get().toShortString() + ": " + ex);
                } finally {
                    clear(h);
                }
            }
        });
        h.assertTrue(errors.isEmpty(), String.join(" | ", errors));
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void everyCreeperTakesEveryKindOfDamageAndDies(GameTestHelper h) {
        List<String> errors = new ArrayList<>();
        withoutGriefing(h, () -> {
            NightmareState.forceEnabled(true);
            NightmareState.forceMoreVariants(true);
            NightmareState.force(NightmareStage.HARDMODE, false, false);
            for (var t : types()) {
                String name = t.get().toShortString();
                try {
                    Creeper c = spawn(h, t.get());
                    if (c instanceof GlitchCreeper g) {
                        g.sink = (p, seed) -> {};
                    }
                    Player p = player(h, 3.5);
                    p.getAbilities().invulnerable = false;
                    var s = c.damageSources();
                    DamageSource[] sources = {
                            s.generic(), s.onFire(), s.inFire(), s.lava(), s.drown(), s.fall(), s.magic(), s.cactus(), s.wither(), s.fellOutOfWorld(),
                            s.explosion(c, c), s.explosion(null, null), s.playerAttack(p), s.thrown(c, p), s.sting(c), s.lightningBolt(), s.inWall(), s.freeze(),
                    };
                    for (DamageSource src : sources) {
                        c.hurt(src, 1.0F);
                    }
                    // a player hits it with a few different things in hand
                    for (ItemStack held : new ItemStack[] {ItemStack.EMPTY, new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.IRON_SWORD), new ItemStack(Items.SHEARS), new ItemStack(Items.STICK)}) {
                        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held.copy());
                        c.hurt(s.playerAttack(p), 1.0F);
                        p.attack(c);
                    }
                    // shears, the Nightmare way
                    if (!c.isRemoved()) {
                        c.setHealth(c.getMaxHealth());
                        NightmareEvents.shearExplode(c);
                        if (!c.isRemoved()) {
                            errors.add(name + ": shears left the creeper alive");
                        }
                    }
                    // killed by a player with a pickaxe and by the void (loot, heads, drops)
                    Creeper k = spawn(h, t.get());
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
                    k.hurt(k.damageSources().playerAttack(p), 1000.0F);
                    if (!k.isRemoved() && k.isAlive()) {
                        k.kill();
                    }
                    Creeper v = spawn(h, t.get());
                    v.hurt(v.damageSources().genericKill(), 1000.0F);
                } catch (Throwable ex) {
                    errors.add(name + ": " + ex);
                } finally {
                    clear(h);
                }
            }
        });
        h.assertTrue(errors.isEmpty(), String.join(" | ", errors));
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void hellEventSwapsCreepersWithoutErrors(GameTestHelper h) {
        List<String> errors = new ArrayList<>();
        withoutGriefing(h, () -> {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.POST_WITHER, false, false);
            NightmareState.forceHell(true);
            HellEvents.swapEnabled = true;
            try {
                for (int i = 0; i < 80; i++) {
                    Creeper c = EntityType.CREEPER.create(h.getLevel());
                    Vec3 at = h.absoluteVec(new Vec3(3.5, 1.0, 3.5));
                    c.moveTo(at.x, at.y, at.z, 0, 0);
                    h.getLevel().addFreshEntity(c);
                }
            } catch (Throwable ex) {
                errors.add("hell swap: " + ex);
            } finally {
                clear(h);
            }
        });
        h.assertTrue(errors.isEmpty(), String.join(" | ", errors));
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void bloodMoonFireCreeperThrowsFireballs(GameTestHelper h) {
        var level = h.getLevel();
        NightmareState.forceEnabled(true);
        NightmareState.force(NightmareStage.POST_WITHER, true, false);
        try {
            // high above the terrain (the test grid sits inside hills, a wall in the way blocks the line of sight)
            Creeper fire = h.spawn(BtcfMobs.FIRE_CREEPER.get(), new BlockPos(1, 200, 1));
            fire.setNoGravity(true);
            Player p = player(h, 1.5);
            Vec3 far = h.absoluteVec(new Vec3(1.5, 200.0, 12.5));
            p.setPos(far.x, far.y, far.z);
            fire.setTarget(p);
            var goal = fire.goalSelector.getAvailableGoals().stream()
                    .filter(w -> w.getGoal().getClass().getSimpleName().equals("FireballGoal")).findFirst();
            h.assertTrue(goal.isPresent(), "the fire creeper has its fireball goal");
            for (int i = 0; i < 120; i++) {
                goal.get().getGoal().tick();
            }
            var air = new AABB(h.absolutePos(POS)).inflate(40, 260, 40);
            var fireballs = level.getEntitiesOfClass(SmallFireball.class, air);
            long balls = fireballs.size();
            fireballs.forEach(Entity::discard);
            fire.discard();
            h.assertTrue(balls >= 1, "a Blood Moon fire creeper threw a fireball at a far target, found " + balls + ", los " + fire.hasLineOfSight(p));
        } finally {
            clear(h);
            off();
        }
        h.succeed();
    }

    /** Probe: a creeper that carries the infinite speed effect leaves a lingering cloud when it blows. It must not hand that out for ever. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void blastCloudDoesNotCarryAnInfiniteEffect(GameTestHelper h) {
        withoutGriefing(h, () -> {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.POST_WITHER, false, false);
            Creeper c = spawn(h, EntityType.CREEPER);
            c.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED,
                    net.minecraft.world.effect.MobEffectInstance.INFINITE_DURATION, 0, false, false));
            c.ignite();
            for (int i = 0; i < 60 && !c.isRemoved(); i++) {
                c.tick();
            }
            for (AreaEffectCloud cloud : h.getLevel().getEntitiesOfClass(AreaEffectCloud.class, new AABB(h.absolutePos(POS)).inflate(8))) {
                CompoundTag tag = new CompoundTag();
                cloud.save(tag);
                var list = tag.getList("effects", 10);
                for (int i = 0; i < list.size(); i++) {
                    CompoundTag e = list.getCompound(i);
                    h.assertTrue(e.getInt("duration") != -1, "the blast cloud carries an infinite effect " + e);
                }
            }
            clear(h);
        });
        h.succeed();
    }
}
