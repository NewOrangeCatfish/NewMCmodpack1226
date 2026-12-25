package io.github.neworangecatfish.btcf.difficulty;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.loot.StoneShovelRule;
import io.github.neworangecatfish.btcf.mob.MobRules;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW world rules that hang on the difficulty mode (read from BTW CE 3.1.1, CC BY 4.0): no building while in the air,
 * building and digging startle animals, and digging dirt without a shovel loosens the dirt around it.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class WorldRules {
    /** BTW World.notifyNearbyAnimalsOfPlayerBlockAddOrRemove: 8 blocks to the sides, 4 up and down. */
    private static final double STARTLE_SIDE = 8.0;
    private static final double STARTLE_HEIGHT = 4.0;

    /** BTW Entity.canPlayerEdit: not on the ground, not in water, not climbing, not riding. */
    public static boolean isAirborne(Player p) {
        return !p.getAbilities().instabuild && !p.getAbilities().flying && !p.isSpectator() && !p.onGround()
                && !p.isInWater() && !p.onClimbable() && !p.isPassenger() && !(p instanceof FakePlayer);
    }

    @SubscribeEvent
    public static void noBuildingInTheAir(PlayerInteractEvent.RightClickBlock e) {
        Player p = e.getEntity();
        if (e.getItemStack().getItem() instanceof BlockItem && isAirborne(p) && !Modes.of(p).placeInAir()) {
            e.setUseItem(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void serverStarted(ServerStartedEvent e) {
        MobRules.apply(DifficultyData.current(e.getServer()));
    }

    // ---- startling ----

    public static boolean startles(Animal a) {
        // The animals BTW 1.6.4 had. Newer ones (bees, llamas, goats) would turn hostile instead of fleeing; a llama is
        // an AbstractHorse, so it needs naming. Wild wolves do turn on the builder in BTW too (WolfEntity's own startle).
        return a instanceof Cow || a instanceof Pig || a instanceof Sheep || a instanceof Chicken || a instanceof Ocelot
                || a instanceof Wolf || a instanceof AbstractHorse && !(a instanceof Llama);
    }

    public static void startle(Player p, BlockPos pos) {
        if (p.getAbilities().instabuild || p instanceof FakePlayer
                || !DifficultyData.current(p.getServer()).getBool("ShouldPlacingBreakingBlocksStartleAnimals")) {
            return;
        }
        var box = new net.minecraft.world.phys.AABB(pos).inflate(STARTLE_SIDE, STARTLE_HEIGHT, STARTLE_SIDE);
        for (Animal a : p.level().getEntitiesOfClass(Animal.class, box, WorldRules::startles)) {
            if (a.isAlive() && !(a instanceof TamableAnimal t && t.isTame())
                    && !(a instanceof AbstractHorse h && h.isTamed())) {
                a.setLastHurtByMob(p);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void placed(BlockEvent.EntityPlaceEvent e) {
        if (e.getEntity() instanceof Player p && !p.level().isClientSide && e.getPlacedBlock().blocksMotion()) {
            startle(p, e.getPos());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void broke(BlockEvent.BreakEvent e) {
        Player p = e.getPlayer();
        if (!(e.getLevel() instanceof ServerLevel level) || p == null) {
            return;
        }
        if (e.getState().blocksMotion()) {
            startle(p, e.getPos());
        }
        loosenNeighbours(level, e.getPos(), e.getState(), p);
    }

    // ---- loose dirt ----

    private static boolean isGrassy(BlockState s) {
        return s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.MYCELIUM) || s.is(Blocks.PODZOL);
    }

    private static boolean isDirt(BlockState s) {
        return s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.ROOTED_DIRT) || s.is(Blocks.DIRT_PATH);
    }

    /**
     * BTW DirtBlock.onDirtDugWithImproperTool: every dirt block touching the hole turns loose (and may fall). A grass
     * block only does when the hole is right under it, and only in modes with {@code ShouldGrassLoosenWhenDigging}.
     */
    public static void loosenNeighbours(ServerLevel level, BlockPos pos, BlockState broken, Player p) {
        if (p.getAbilities().instabuild || !(isDirt(broken) || isGrassy(broken))) {
            return;
        }
        var tool = p.getMainHandItem();
        DifficultyMode mode = DifficultyData.current(level.getServer());
        boolean shovelled = tool.isCorrectToolForDrops(broken)
                && !StoneShovelRule.blocksDrops(tool, broken, mode.getBool("DoesStoneShovelDropPiles"));
        if (shovelled) {
            return;
        }
        BlockState loose = BtcfBlocks.get("loose_dirt").defaultBlockState();
        for (Direction d : Direction.values()) {
            BlockPos at = pos.relative(d);
            BlockState s = level.getBlockState(at);
            if (isDirt(s) || (d == Direction.UP && isGrassy(s) && mode.getBool("ShouldGrassLoosenWhenDigging"))) {
                level.setBlock(at, loose, 3);
            }
        }
    }

    private WorldRules() {}
}
