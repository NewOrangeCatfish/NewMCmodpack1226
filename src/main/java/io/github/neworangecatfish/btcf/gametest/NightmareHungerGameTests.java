package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareDamage;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.NightmareToggles;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** What actions and damage cost in hunger with Nightmare Mode off and on, through a real player. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareHungerGameTests {
    @GameTest(template = "empty", batch = "nmActionCosts")
    public static void jumpsHitsAndTheCrankCostLessOrMoreWithNightmareOn(GameTestHelper h) {
        ServerPlayer p = PathPlayers.join(h, new BlockPos(1, 2, 1));
        NightmareState.forceChallenges2(null, false);
        NightmareToggles.forceModes(false, false, false);
        try {
            double mult = DifficultyData.current(h.getLevel().getServer())
                    .getDouble(DifficultyMode.HUNGER_INTENSIVE_ACTION_COST_MULTIPLIER);
            Cow cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 2, 2));
            BlockPos crank = new BlockPos(3, 2, 3);
            for (boolean on : new boolean[] {false, true}) {
                NightmareState.forceEnabled(on);
                String mode = on ? " with Nightmare on" : " with Nightmare off";

                p.setSprinting(false);
                p.setOnGround(true);
                float before = exhaustion(p);
                p.jumpFromGround();
                expect(h, p, before, (float) ((on ? 0.17 : 0.2) * mult), "a jump" + mode);

                p.setSprinting(true);
                p.setOnGround(true);
                before = exhaustion(p);
                p.jumpFromGround();
                expect(h, p, before, (float) ((on ? 0.75 : 1.0) * mult), "a sprint jump" + mode);
                p.setSprinting(false);

                p.resetAttackStrengthTicker();
                cow.invulnerableTime = 0;
                cow.setHealth(cow.getMaxHealth());
                before = exhaustion(p);
                p.attack(cow);
                expect(h, p, before, on ? 0.2f : 0.3f, "a hit" + mode);

                h.setBlock(crank, PowerRegistry.HAND_CRANK.get());
                p.getFoodData().setFoodLevel(20);
                before = exhaustion(p);
                BlockPos abs = h.absolutePos(crank);
                h.getBlockState(crank).use(h.getLevel(), p, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
                expect(h, p, before, (float) ((on ? 3.0 : 1.0) * mult), "a crank turn" + mode);
                h.setBlock(crank, net.minecraft.world.level.block.Blocks.AIR);
            }
        } finally {
            NightmareState.forceEnabled(null);
            NightmareState.forceChallenges2(null, null);
            NightmareToggles.forceModes(null, null, null);
            PathPlayers.leave(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmDamageCosts")
    public static void aRealHitDrainsWhatTheSourceSays(GameTestHelper h) {
        ServerPlayer p = PathPlayers.join(h, new BlockPos(1, 2, 1));
        PathPlayers.endSpawnProtection(p);
        NightmareState.forceChallenges2(null, false);
        NightmareToggles.forceModes(false, false, false);
        try {
            Squid squid = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(3, 2, 3));
            for (boolean on : new boolean[] {false, true}) {
                NightmareState.forceEnabled(on);
                String mode = on ? " with Nightmare on" : " with Nightmare off";
                // BTW: armour-affected damage 0.3; armour bypassing damage nothing. Nightmare gives some of those a cost.
                hit(h, p, NightmareDamage.sawSource(h.getLevel(), io.github.neworangecatfish.btcf.machine.MachineTags.SAW_DAMAGE),
                        on ? 0.5f : 0.3f, "a saw" + mode);
                hit(h, p, p.damageSources().fall(), on ? 0.1f : 0f, "a fall" + mode);
                hit(h, p, p.damageSources().generic(), on ? 0.2f : 0f, "generic damage" + mode);
                hit(h, p, SquidEvents.headCrabSource(squid), on ? 0.1f : 0f, "a squid on the head" + mode);
            }
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            p.tick();
            p.setHealth(20f);
            p.invulnerableTime = 0;
            h.assertTrue(p.hurt(SquidEvents.headCrabSource(squid), 1f), "the squid bite did not hurt");
            h.assertTrue(Math.abs(p.getHealth() - 19f) < 1e-4f, "the bite ignores armour, health " + p.getHealth());
        } finally {
            NightmareState.forceEnabled(null);
            NightmareState.forceChallenges2(null, null);
            NightmareToggles.forceModes(null, null, null);
            PathPlayers.leave(p);
        }
        h.succeed();
    }

    private static void hit(GameTestHelper h, ServerPlayer p, DamageSource source, float cost, String what) {
        p.setHealth(20f);
        p.invulnerableTime = 0;
        float before = exhaustion(p);
        h.assertTrue(p.hurt(source, 1f), what + " did not hurt");
        expect(h, p, before, cost, what);
    }

    private static float exhaustion(ServerPlayer p) {
        return BtcfPlayerData.get(p).hunger.exhaustion();
    }

    private static void expect(GameTestHelper h, ServerPlayer p, float before, float cost, String what) {
        float got = exhaustion(p) - before;
        h.assertTrue(Math.abs(got - cost) < 1e-4f, what + " cost " + got + " exhaustion, expected " + cost);
    }
}
