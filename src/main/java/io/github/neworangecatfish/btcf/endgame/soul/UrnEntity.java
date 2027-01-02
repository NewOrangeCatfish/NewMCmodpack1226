package io.github.neworangecatfish.btcf.endgame.soul;

import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A thrown soul urn. On impact it possesses the creature it hit, or builds a golem or wither if it landed on a build,
 * or releases a loose soul that looks for a creature within 4 blocks and then for a build within 2 blocks.
 */
public class UrnEntity extends ThrowableItemProjectile {
    public static final double LOOSE_SOUL_RANGE = 4.0;
    public static final int BUILD_RANGE = 2;

    public UrnEntity(EntityType<? extends UrnEntity> type, Level level) {
        super(type, level);
    }

    public UrnEntity(Level level, LivingEntity thrower) {
        super(EndgameRegistry.URN.get(), thrower, level);
    }

    public UrnEntity(Level level, double x, double y, double z) {
        super(EndgameRegistry.URN.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return EndgameRegistry.soulUrn();
    }

    @Override
    public void onHit(HitResult hit) {
        super.onHit(hit);
        if (level().isClientSide) return;
        discard();
        ServerLevel level = (ServerLevel) level();
        ServerPlayer cause = getOwner() instanceof ServerPlayer p ? p : null;
        boolean loose = true;
        if (hit instanceof EntityHitResult ehr) {
            ehr.getEntity().hurt(damageSources().thrown(this, getOwner()), 0.0F); // BTW: a hit with no damage, felt and resented
            if (ehr.getEntity() instanceof net.minecraft.world.entity.monster.ZombieVillager zv && SoulCure.start(zv, cause)) loose = false;
            else if (ehr.getEntity() instanceof Mob m && Possession.possess(m, cause, Possession.SRC_URN)) loose = false;
        } else if (hit instanceof BlockHitResult bhr) {
            if (io.github.neworangecatfish.btcf.groth.NetherGrothBlock.fertilizeWithSoul(level, bhr.getBlockPos())) loose = false;
            else if (io.github.neworangecatfish.btcf.flora.BloodWoodSaplingBlock.fertilizeWithSoul(level, bhr.getBlockPos())) loose = false;
            else if (SoulStructures.attempt(level, bhr.getBlockPos())) loose = false;
        }
        if (loose) looseSoul(level, hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, cause);
        level.levelEvent(2248, blockPosition(), 0);
    }

    /** Nearest-first is not specified in BTW: the first creature found in the box takes the soul, else a random block in range tries a build. */
    void looseSoul(ServerLevel level, double x, double y, double z, ServerPlayer cause) {
        AABB box = new AABB(x - LOOSE_SOUL_RANGE, y - LOOSE_SOUL_RANGE, z - LOOSE_SOUL_RANGE, x + LOOSE_SOUL_RANGE, y + LOOSE_SOUL_RANGE, z + LOOSE_SOUL_RANGE);
        for (Mob m : level.getEntitiesOfClass(Mob.class, box, Possession::canSoulAffect)) {
            if (Possession.possess(m, cause, Possession.SRC_URN)) return;
        }
        List<BlockPos> cells = new ArrayList<>();
        BlockPos c = BlockPos.containing(x, y, z);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-BUILD_RANGE, -BUILD_RANGE, -BUILD_RANGE), c.offset(BUILD_RANGE, BUILD_RANGE, BUILD_RANGE))) {
            cells.add(p.immutable());
        }
        Collections.shuffle(cells, new java.util.Random(level.random.nextLong()));
        for (BlockPos p : cells) if (SoulStructures.attempt(level, p)) return;
    }
}
