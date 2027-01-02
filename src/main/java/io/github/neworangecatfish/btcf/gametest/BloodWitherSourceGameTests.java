package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherMobs;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.FallingChicken;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Bloodwither rules the comparison with the Nightmare Mode source found missing or wrong (2027-01-02). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BloodWitherSourceGameTests {
    @GameTest(template = "empty", batch = "bwSourceRules")
    public static void theBossFollowsItsSource(GameTestHelper h) {
        // a ritual built at height 64 pulls up the people standing around it, although the arena is at 200
        BlockPos ritual = new BlockPos(10, 64, 10);
        h.assertTrue(BloodWither.pulledUp(new Vec3(20.0, 64.0, 10.0), ritual), "ten blocks from the ritual");
        h.assertTrue(!BloodWither.pulledUp(new Vec3(40.0, 64.0, 10.0), ritual), "thirty blocks off is left");

        // never added to the level: nothing here may mark the world or be seen by other tests
        BloodWither w = BloodWitherMobs.BLOOD_WITHER.get().create(h.getLevel());
        BlockPos at = h.absolutePos(new BlockPos(3, 4, 3));
        w.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        h.assertTrue(!w.canBeCollidedWith(), "no solid body");
        w.wake();
        w.setPhaseForTest(2);
        Arrow arrow = EntityType.ARROW.create(h.getLevel());
        arrow.setPos(at.getX() + 0.5, at.getY() + 1, at.getZ() + 3.0);
        float before = w.getHealth();
        h.assertTrue(w.hurt(h.getLevel().damageSources().arrow(arrow, null), 9.0F) && w.getHealth() < before,
                "arrows hurt it in the last phase");

        WitherSkull skull = new WitherSkull(h.getLevel(), w, 0.0, -1.0, 0.0);
        var stone = Blocks.STONE.defaultBlockState();
        var glass = Blocks.OBSIDIAN.defaultBlockState();
        h.assertTrue(skull.getBlockExplosionResistance(null, h.getLevel(), at, stone, stone.getFluidState(), 6.0F) == 0.8F,
                "its ordinary skulls break like blue ones");
        h.assertTrue(skull.getBlockExplosionResistance(null, h.getLevel(), at, glass, glass.getFluidState(), 1200.0F) == 1200.0F,
                "but not the arena floor");

        FallingChicken chicken = BloodWitherMobs.FALLING_CHICKEN.get().create(h.getLevel());
        chicken.setPos(at.getX() + 0.5, at.getY() + 20, at.getZ() + 0.5);
        for (int i = 0; i < 100; i++) {
            chicken.aiStep();
        }
        double fall = chicken.getDeltaMovement().y;
        h.assertTrue(fall < -0.12 && fall > -0.3, "the chickens float down slowly: " + fall);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwSourceAway", timeoutTicks = 60)
    public static void outOfTheFightItDoesNotShootAndItsBlazesAreEclipsed(GameTestHelper h) {
        var level = h.getLevel();
        NightmareState.forceEnabled(true);
        BloodWitherGameTests.Progress snap = BloodWitherGameTests.snap(level);
        try {
            BloodWither w = BloodWitherMobs.BLOOD_WITHER.get().create(level);
            BlockPos at = h.absolutePos(new BlockPos(3, 20, 3));
            w.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            AABB box = new AABB(at).inflate(8);
            WitherSkull idle = new WitherSkull(level, w, 0.0, 1.0, 0.0);
            idle.setPos(at.getX() + 0.5, at.getY() + 5, at.getZ() + 0.5);
            h.assertTrue(!level.addFreshEntity(idle), "no stray skulls while it is away");
            w.wake();
            WitherSkull shot = new WitherSkull(level, w, 0.0, 1.0, 0.0);
            shot.setPos(at.getX() + 0.5, at.getY() + 5, at.getZ() + 0.5);
            h.assertTrue(level.addFreshEntity(shot), "awake it shoots");
            level.getEntitiesOfClass(WitherSkull.class, box).forEach(Entity::discard);

            var target = h.makeMockPlayer();
            target.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 2.5);
            w.setOrigin(at.getX(), at.getY(), at.getZ());
            w.setPlayerTarget(target);
            w.startAttack(6);
            w.executeAttack(6, -1);
            List<Entity> blazes = w.trackedEntities();
            long marked = blazes.stream().filter(e -> e.getPersistentData().getBoolean(NightmareMobs.ECLIPSED)).count();
            h.assertTrue(blazes.size() == 5 && marked == 3, "three of the five blazes are eclipsed: " + marked + " of " + blazes.size());
            blazes.forEach(Entity::discard);
        } finally {
            NightmareState.forceEnabled(null);
            BloodWitherGameTests.restore(level, snap);
            BloodWither.clearActive();
        }
        h.succeed();
    }
}
