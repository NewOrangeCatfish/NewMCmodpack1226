package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Nightmare Mode Dung Creeper (idea from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): a plain creeper that bursts
 * into four pieces of dung when it blows up. Needs the challenge config More Variants. The dung apple drop is not ported.
 */
public class DungCreeper extends NightmareCreeper {
    public DungCreeper(EntityType<? extends Creeper> type, Level level) {
        super(type, level, 30);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes();
    }

    @Override
    protected void onBlast() {
        Item dung = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "dung"));
        if (dung == null || level().isClientSide) {
            return;
        }
        int pieces = io.github.neworangecatfish.btcf.nightmare.NightmareToggles.cancer()
                ? io.github.neworangecatfish.btcf.core.nightmare.CancerRules.DUNG_PIECES : 4;
        for (int i = 0; i < pieces; i++) {
            double theta = random.nextDouble() * 2 * Math.PI;
            double phi = random.nextDouble() * Math.PI;
            double radius = 0.5 + random.nextDouble() * 0.5;
            double dx = radius * Math.sin(phi) * Math.cos(theta);
            double dy = radius * Math.cos(phi);
            double dz = radius * Math.sin(phi) * Math.sin(theta);
            ItemEntity item = new ItemEntity(level(), getX() + dx, getY() + dy, getZ() + dz, new ItemStack(dung));
            item.setDeltaMovement(dx * 0.5, dy * 0.5, dz * 0.5);
            level().addFreshEntity(item);
        }
    }

    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return NightmareState.moreVariants() && nightmareSpawn(type, level, reason, pos, random);
    }
}
