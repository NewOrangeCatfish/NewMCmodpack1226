package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode Obsidian Fish (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): a silverfish of obsidian that
 * hatches (1 in 8) when a player breaks obsidian without silk touch or a netherite pickaxe. 12 health, armour 10, speed 0.5, damage 4,
 * fire immune. It is hurt only by a player holding a pickaxe; any other hand just loses 8 durability. Fall, fire, lava and drowning do
 * nothing. Drops 1 to 3 obsidian shards (and darksun fragments when eclipsed). Does not spawn on its own.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public class ObsidianFish extends Silverfish {
    public ObsidianFish(EntityType<? extends Silverfish> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Silverfish.createAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                // Nightmare Mode sets 0.5 on a 1.6.4 silverfish, whose own speed is 0.6; scaled to today's 0.25
                .add(Attributes.MOVEMENT_SPEED, 0.25 * 0.5 / 0.6)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    private static boolean blacklisted(DamageSource src) {
        return src.is(DamageTypes.FALL) || src.is(DamageTypes.FALLING_BLOCK) || src.is(DamageTypes.LAVA) || src.is(DamageTypes.IN_FIRE)
                || src.is(DamageTypes.ON_FIRE) || src.is(DamageTypes.DROWN);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (blacklisted(source)) {
            return false;
        }
        if (source.getEntity() instanceof Player p) {
            ItemStack held = p.getMainHandItem();
            if (held.isEmpty()) {
                return false;
            }
            if (!io.github.neworangecatfish.btcf.item.ToolKinds.isPickaxe(held)) {
                held.hurtAndBreak(8, p, pl -> pl.broadcastBreakEvent(EquipmentSlot.MAINHAND));
                return false;
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(new ItemStack(NightmareItems.OBSIDIAN_SHARD.get(), random.nextInt(3) + 1));
        if (recentlyHit && NightmareMobs.isEclipsed(this)) {
            int sun = io.github.neworangecatfish.btcf.nightmare.NightmareDrops.darksunCount(random, looting);
            if (sun > 0) {
                spawnAtLocation(new ItemStack(NightmareItems.DARKSUN_FRAGMENT.get(), sun));
            }
        }
    }

    /** Breaking obsidian can hatch an Obsidian Fish (1 in 8) that goes for the player. */
    @SubscribeEvent
    public static void obsidianBroken(BlockEvent.BreakEvent e) {
        if (!NightmareState.enabled() || !(e.getLevel() instanceof net.minecraft.server.level.ServerLevel level)
                || !e.getState().is(net.minecraft.world.level.block.Blocks.OBSIDIAN)) {
            return;
        }
        Player p = e.getPlayer();
        ItemStack held = p.getMainHandItem();
        boolean silk = net.minecraft.world.item.enchantment.EnchantmentHelper.getTagEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH, held) > 0
                || net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH, held) > 0;
        boolean strong = io.github.neworangecatfish.btcf.item.ToolKinds.isPickaxe(held) && io.github.neworangecatfish.btcf.item.ToolKinds.level(held) > 3;
        if (p.isCreative() || silk || strong || level.random.nextInt(8) != 0) {
            return;
        }
        spawnFor(level, e.getPos(), p);
    }

    /** Puts a fish at the block and sets it on the player. */
    public static ObsidianFish spawnFor(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, Player target) {
        ObsidianFish fish = BtcfMobs.OBSIDIAN_FISH.get().create(level);
        if (fish == null) {
            return null;
        }
        fish.moveTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        fish.setTarget(target);
        level.addFreshEntity(fish);
        return fish;
    }
}
