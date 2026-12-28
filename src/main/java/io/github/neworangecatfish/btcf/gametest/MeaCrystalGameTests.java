package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mea.DriedCrystal;
import io.github.neworangecatfish.btcf.mea.MeaCrystals;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** M.E.A.'s dried End crystals. High in the air, so that the crystal's blast reaches no blocks. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MeaCrystalGameTests {

    private static EndCrystal crystal(GameTestHelper helper, BlockPos relative) {
        ServerLevel level = helper.getLevel();
        EndCrystal c = EntityType.END_CRYSTAL.create(level);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(relative));
        c.moveTo(at.x, at.y, at.z, 0, 0);
        level.addFreshEntity(c);
        return c;
    }

    @GameTest(template = "empty", batch = "meaCrystals", timeoutTicks = 100)
    public static void hitCrystalDriesAndAHealthyOneChargesItBack(GameTestHelper helper) {
        MeaCrystals.force(true);
        ServerLevel level = helper.getLevel();
        EndCrystal first = crystal(helper, new BlockPos(1, 40, 1));
        Pig attacker = EntityType.PIG.create(level);
        Vec3 pigAt = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 40, 3)));
        attacker.moveTo(pigAt.x, pigAt.y, pigAt.z, 0, 0);
        attacker.setNoAi(true);
        attacker.setNoGravity(true);
        level.addFreshEntity(attacker);

        helper.assertTrue(first.hurt(level.damageSources().mobAttack(attacker), 1), "the hit lands");
        helper.assertTrue(!first.isRemoved() && DriedCrystal.isDried(first), "the crystal stays, dried");
        var bolts = level.getEntitiesOfClass(LightningBolt.class, new AABB(pigAt, pigAt).inflate(2));
        helper.assertTrue(!bolts.isEmpty(), "lightning strikes the attacker");
        // A bolt flashes again for a random time and would hit the crystal once it works again, drying it a second time.
        bolts.forEach(LightningBolt::discard);
        helper.assertTrue(!first.hurt(level.damageSources().generic(), 1) && !first.isRemoved(), "a dried crystal cannot be hurt");

        CompoundTag saved = first.saveWithoutId(new CompoundTag());
        EndCrystal loaded = EntityType.END_CRYSTAL.create(level);
        loaded.load(saved);
        helper.assertTrue(DriedCrystal.isDried(loaded), "dried is saved");

        EndCrystal second = crystal(helper, new BlockPos(7, 40, 1));
        EnderDragon dragon = EntityType.ENDER_DRAGON.create(level);
        dragon.setNoAi(true);
        dragon.moveTo(first.getX(), first.getY(), first.getZ(), 0, 0);
        dragon.nearestCrystal = first;
        dragon.aiStep();
        helper.assertTrue(dragon.nearestCrystal != first, "a dried crystal heals no dragon");

        DriedCrystal dried = (DriedCrystal) first;
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(dried.btcf$charger() != null, "a healthy crystal charges it");
            helper.assertTrue(dried.btcf$charge() > 0 && first.getBeamTarget() != null, "with a beam, and the charge counts up");
            dried.btcf$setCharge(MeaCrystals.CHARGE_TICKS - 5);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(!DriedCrystal.isDried(first), "after 640 ticks of charge it works again");
            helper.assertTrue(first.getBeamTarget() == null, "and the beam is gone");
            MeaCrystals.force(false);
            second.hurt(level.damageSources().explosion(null, null), 1);
            helper.assertTrue(second.isRemoved(), "switched off, a hit crystal is gone as in the game");
            MeaCrystals.force(null);
            first.discard();
            attacker.discard();
            helper.succeed();
        });
    }
}
