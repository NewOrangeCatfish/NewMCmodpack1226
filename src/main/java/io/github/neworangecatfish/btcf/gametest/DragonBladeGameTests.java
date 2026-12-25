package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.dragonblade.DragonBladeRegistry;
import io.github.neworangecatfish.btcf.dragonblade.StormCapacitorBlock;
import io.github.neworangecatfish.btcf.dragonblade.StormCapacitorBlockEntity;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

/** The element dragon bone blades and the Storm Capacitor. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class DragonBladeGameTests {

    private static StormCapacitorBlockEntity place(GameTestHelper h, BlockPos pos, BlockState rod) {
        h.setBlock(pos.below(), Blocks.STONE);
        h.setBlock(pos, DragonBladeRegistry.STORM_CAPACITOR.get());
        h.setBlock(pos.above(), rod);
        return (StormCapacitorBlockEntity) h.getBlockEntity(pos);
    }

    /** The rod must not stay in the world: a BTW rod draws every later test's lightning within 128 blocks to itself. */
    private static void clearAndSucceed(GameTestHelper h, BlockPos capacitor) {
        h.setBlock(capacitor.above(), Blocks.AIR);
        h.setBlock(capacitor, Blocks.AIR);
        h.succeed();
    }

    /** A real bolt on the block above the rod, the way a thunderstorm aims at a rod. */
    private static void strike(GameTestHelper h, BlockPos capacitor, boolean stayHere) {
        BlockPos at = h.absolutePos(capacitor.above(2));
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(h.getLevel());
        bolt.moveTo(Vec3.atBottomCenterOf(at));
        bolt.setDamage(0);
        if (stayHere) {
            bolt.getPersistentData().putBoolean("btcf_rod_redirected", true); // no BTW rod elsewhere in the world may draw it away
        }
        h.getLevel().addFreshEntity(bolt);
    }

    @GameTest(template = "empty", batch = "dragonblade_rod")
    public static void aStrikeOnTheRodStoresASparkCharge(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        StormCapacitorBlockEntity capacitor = place(h, pos,
                Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, Direction.UP));
        h.assertTrue(capacitor.stored() == 0, "new capacitor is empty");
        strike(h, pos, true);
        h.assertTrue(capacitor.stored() == 1, "one strike, one charge, was " + capacitor.stored());
        h.assertTrue(h.getBlockState(pos).getValue(StormCapacitorBlock.CHARGED), "shows as charged");
        h.assertTrue(h.getBlockState(pos).getAnalogOutputSignal(h.getLevel(), h.absolutePos(pos)) > 0, "comparator sees the charge");
        IItemHandler out = capacitor.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN).orElse(null);
        h.assertTrue(out != null, "hoppers and pipes can reach it");
        ItemStack in = new ItemStack(DragonBladeRegistry.SPARK_CHARGE.get());
        h.assertTrue(out.insertItem(0, in, false).getCount() == 1, "nothing can be put in");
        ItemStack got = out.extractItem(0, 64, false);
        h.assertTrue(got.is(DragonBladeRegistry.SPARK_CHARGE.get()) && got.getCount() == 1, "the charge comes out, got " + got);
        h.assertTrue(capacitor.stored() == 0 && !h.getBlockState(pos).getValue(StormCapacitorBlock.CHARGED), "empty again");
        clearAndSucceed(h, pos);
    }

    @GameTest(template = "empty", batch = "dragonblade_btwrod")
    public static void theBtwRodChargesItToo(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        StormCapacitorBlockEntity capacitor = place(h, pos, BtcfBlocks.get("lightning_rod").defaultBlockState());
        strike(h, pos, true);
        h.assertTrue(capacitor.stored() == 1, "the BTW rod charges it, was " + capacitor.stored());
        clearAndSucceed(h, pos);
    }

    @GameTest(template = "empty", batch = "dragonblade_norod")
    public static void noRodNoCharge(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        StormCapacitorBlockEntity capacitor = place(h, pos, Blocks.AIR.defaultBlockState());
        strike(h, pos, true);
        h.assertTrue(capacitor.stored() == 0, "a strike without a rod stores nothing");
        clearAndSucceed(h, pos);
    }

    private static Player holding(GameTestHelper h, net.minecraft.world.item.Item blade) {
        Player p = h.makeMockPlayer();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(blade));
        return p;
    }

    /** Health the mob loses from a 10 damage melee hit with this blade in hand. */
    static float loss(GameTestHelper h, LivingEntity mob, net.minecraft.world.item.Item blade) {
        Player p = holding(h, blade);
        mob.setHealth(mob.getMaxHealth());
        mob.invulnerableTime = 0;
        float before = mob.getHealth();
        if (mob instanceof EnderDragon dragon) {
            dragon.hurt(dragon.head, h.getLevel().damageSources().playerAttack(p), 10.0F);
        } else {
            mob.hurt(h.getLevel().damageSources().playerAttack(p), 10.0F);
        }
        return before - mob.getHealth();
    }

    @GameTest(template = "empty", batch = "dragonblade_bonus")
    public static void theSparkBladeHitsTheEnderDragonHarder(GameTestHelper h) {
        EnderDragon dragon = EntityType.ENDER_DRAGON.create(h.getLevel()); // never added: only hit
        dragon.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
        float spark = loss(h, dragon, DragonBladeRegistry.SPARK_BLADE.get());
        float rime = loss(h, dragon, DragonBladeRegistry.RIME_BLADE.get());
        h.assertTrue(Math.abs(rime - 10.0F) < 0.01F, "the wrong element gives no bonus, lost " + rime);
        h.assertTrue(Math.abs(spark - 15.0F) < 0.01F, "spark is +50% on the Ender Dragon, lost " + spark);
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 2, 1));
        h.assertTrue(Math.abs(loss(h, cow, DragonBladeRegistry.SPARK_BLADE.get()) - loss(h, cow, DragonBladeRegistry.RIME_BLADE.get())) < 0.01F,
                "no bonus against other mobs");
        cow.discard();
        h.assertTrue(DragonBladeRegistry.SPARK_BLADE.get().getDamage() == 7.0F, "8 attack damage with the hand");
        h.succeed();
    }

    /** Only with Ice and Fire (REAL_MODS): the real dragons and hits on their body parts. */
    @GameTest(template = "empty", batch = "dragonblade_iaf", timeoutTicks = 200)
    public static void rimeAndEmberCounterTheRealDragons(GameTestHelper h) {
        if (!ModList.get().isLoaded("iceandfire")) {
            h.succeed();
            return;
        }
        String[] ids = {"fire_dragon", "ice_dragon", "lightning_dragon"};
        Mob[] dragons = new Mob[3];
        for (int i = 0; i < 3; i++) {
            dragons[i] = (Mob) ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("iceandfire", ids[i])).create(h.getLevel());
            dragons[i].moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
            dragons[i].setNoAi(true);
        }
        for (int i = 0; i < 3; i++) {
            boolean fire = i == 0;
            float right = loss(h, dragons[i], fire ? DragonBladeRegistry.RIME_BLADE.get() : DragonBladeRegistry.EMBER_BLADE.get());
            float wrong = loss(h, dragons[i], fire ? DragonBladeRegistry.EMBER_BLADE.get() : DragonBladeRegistry.RIME_BLADE.get());
            h.assertTrue(wrong > 0 && right > wrong * 1.3F, ids[i] + ": right blade " + right + ", wrong blade " + wrong);
        }
        // hits on a body part reach the dragon with the bonus
        Mob dragon = dragons[0];
        h.getLevel().addFreshEntity(dragon);
        h.runAfterDelay(10, () -> {
            Entity part = h.getLevel().getEntities((Entity) null, dragon.getBoundingBox().inflate(40),
                    e -> e.getClass().getName().endsWith("EntityDragonPart")).stream().findFirst().orElse(null);
            if (part == null) {
                dragon.discard();
                h.fail("no body part of the dragon found");
                return;
            }
            float right = partLoss(h, dragon, part, DragonBladeRegistry.RIME_BLADE.get());
            float wrong = partLoss(h, dragon, part, DragonBladeRegistry.EMBER_BLADE.get());
            dragon.discard();
            h.assertTrue(wrong > 0 && right > wrong * 1.3F, "part hit: rime " + right + ", ember " + wrong);
            h.succeed();
        });
    }

    private static float partLoss(GameTestHelper h, LivingEntity dragon, Entity part, net.minecraft.world.item.Item blade) {
        Player p = holding(h, blade);
        dragon.setHealth(dragon.getMaxHealth());
        dragon.invulnerableTime = 0;
        float before = dragon.getHealth();
        part.hurt(h.getLevel().damageSources().playerAttack(p), 6.0F); // small: a new dragon has little health
        return before - dragon.getHealth();
    }
}
