package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;

/**
 * Nightmare Mode Stone Zombie (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): an underground zombie
 * (spawns below sea level) that takes no knockback and is hurt by a player only if they hold a stone, iron, diamond, netherite,
 * refined or blood pickaxe or a mattock; any other hit just damages the tool. Drops stone, and ore chunks by the depth it
 * was first seen at. Health and damage by stage are in {@code MobScaling}. Needs More Variants.
 */
public class StoneZombie extends Zombie {
    private int layer = Integer.MIN_VALUE;

    private static final Set<String> TOOLS = Set.of("minecraft:stone_pickaxe", "minecraft:iron_pickaxe", "minecraft:diamond_pickaxe",
            "minecraft:netherite_pickaxe", "btcf:steel_pickaxe", "btcf:mattock", "btcf:nm_blood_pickaxe");

    private static final TagKey<Item> NO_LOOT = ItemTags.create(new ResourceLocation(BtcfInfo.MOD_ID, "ladder_no_loot"));

    public StoneZombie(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes();
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    public static boolean canHurt(ItemStack held) {
        if (held.isEmpty()) {
            return false;
        }
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(held.getItem());
        return key != null && TOOLS.contains(key.toString());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player player) {
            ItemStack held = player.getMainHandItem();
            if (canHurt(held)) {
                return super.hurt(source, amount);
            }
            if (!level().isClientSide && !held.isEmpty()) {
                level().playSound(null, blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.HOSTILE, 0.5F, 0.8F);
                int p = NightmareState.stage().progress();
                held.hurtAndBreak(random.nextInt(4 + p * 2) + p + 1, player, pl -> pl.broadcastBreakEvent(InteractionHand.MAIN_HAND));
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void tick() {
        if (layer == Integer.MIN_VALUE) {
            layer = (int) getY();
        }
        super.tick();
    }

    /** Which ore chunk this depth gives, as {id, count, chance denominator} rows in the order the source rolls them. */
    public static int[][] ores(int layer) {
        if (layer >= 55 && layer <= 70) {
            return new int[][]{{0, 1, 6}};
        } else if (layer >= 40 && layer <= 55) {
            return new int[][]{{0, 1, 4}};
        } else if (layer >= 30 && layer <= 40) {
            return new int[][]{{0, 1, 8}, {1, 1, 8}};
        } else if (layer >= 16 && layer <= 30) {
            return new int[][]{{1, 1, 8}, {2, 1, 8}};
        } else if (layer >= 0 && layer <= 16) {
            return new int[][]{{3, 1, 16}};
        }
        return new int[0][];
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        for (int[] row : ores(layer == Integer.MIN_VALUE ? (int) getY() : layer)) {
            if (random.nextInt(row[2]) != 0) {
                continue;
            }
            Item item = switch (row[0]) {
                case 0 -> ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "iron_ore_chunk"));
                case 1 -> ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "gold_ore_chunk"));
                case 2 -> Items.REDSTONE;
                default -> Items.DIAMOND;
            };
            // the pickaxe ladder takes iron out of mob drops (tag empty without Tinkers, see btcf.loot.RemoveTaggedModifier)
            if (item != null && !new ItemStack(item).is(NO_LOOT)) {
                spawnAtLocation(new ItemStack(item, row[1]));
            }
        }
        Item stone = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "stone"));
        if (stone != null && recentlyHit) {
            spawnAtLocation(new ItemStack(stone));
        }
    }

    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return NightmareState.moreVariants() && pos.getY() < 63 && NightmareCreeper.nightmareSpawn(type, level, reason, pos, random);
    }

    /** Nightmare Mode: never spawns with tools or armour. */
    @Override
    protected void populateDefaultEquipmentSlots(net.minecraft.util.RandomSource random, net.minecraft.world.DifficultyInstance difficulty) {
    }
}
