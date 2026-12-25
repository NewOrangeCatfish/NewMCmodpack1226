package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.underworld.UnderworldBlocks;
import io.github.neworangecatfish.btcf.underworld.UnderworldDrops;
import io.github.neworangecatfish.btcf.underworld.UnderworldPlants;
import io.github.neworangecatfish.btcf.underworld.UnderworldSanity;
import io.github.neworangecatfish.btcf.underworld.UnderworldTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The Underworld's ores, drops, lucid bloom, soul torch and the sanity rules. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class UnderworldPartFourGameTests {
    private static final BlockPos SPOT = new BlockPos(1, 2, 1);

    private static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(id));
    }

    @GameTest(template = "empty", batch = "uwOres")
    public static void titaniumComesToSoulforgedSteelAndTungstenToNothing(GameTestHelper h) {
        h.setBlock(SPOT, UnderworldBlocks.TITANIUM_ORE.get());
        BlockPos at = h.absolutePos(SPOT);
        var steel = new ItemStack(item("btcf:steel_pickaxe"));
        var drops = Block.getDrops(h.getBlockState(SPOT), h.getLevel(), at, null, null, steel);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(UnderworldBlocks.RAW_TITANIUM.get()) && drops.get(0).getCount() == 1,
                "one raw titanium, got " + drops);
        h.assertTrue(Block.getDrops(h.getBlockState(SPOT), h.getLevel(), at, null, null, new ItemStack(Items.IRON_PICKAXE)).isEmpty(),
                "nothing for iron");
        steel.enchant(Enchantments.BLOCK_FORTUNE, 3);
        int most = 0;
        for (int i = 0; i < 40; i++) {
            for (ItemStack got : Block.getDrops(h.getBlockState(SPOT), h.getLevel(), at, null, null, steel)) {
                most = Math.max(most, got.getCount());
            }
        }
        h.assertTrue(most == 2, "fortune gives one more at most, got " + most);
        h.setBlock(SPOT, UnderworldBlocks.TUNGSTEN_ORE.get());
        h.assertTrue(Block.getDrops(h.getBlockState(SPOT), h.getLevel(), at, null, null, steel).isEmpty(), "tungsten stays");
        var features = h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE);
        var ore = features.get(new net.minecraft.resources.ResourceLocation("btcf:uw_titanium_ore"));
        h.assertTrue(ore != null && ore.config() instanceof OreConfiguration, "the vein is defined");
        h.succeed();
    }

    private static List<String> dropsFor(GameTestHelper h, EntityType<?> type, String biome, int times) {
        LivingEntity mob = (LivingEntity) type.create(h.getLevel());
        List<ItemEntity> drops = new ArrayList<>();
        for (int i = 0; i < times; i++) {
            UnderworldDrops.add(new LivingDropsEvent(mob, mob.damageSources().generic(), drops, 0, true), biome);
        }
        return drops.stream().map(e -> ForgeRegistries.ITEMS.getKey(e.getItem().getItem()).getPath()).distinct().sorted().toList();
    }

    @GameTest(template = "empty", batch = "uwDrops")
    public static void creaturesDropByTheLandTheyDieIn(GameTestHelper h) {
        h.assertTrue(dropsFor(h, EntityType.SPIDER, "underworld_blightlands", 60).equals(List.of("nm_underweb_thread")), "blight spider");
        h.assertTrue(dropsFor(h, EntityType.SPIDER, "underworld_flower_fields", 80).equals(List.of("nm_bloom_pollen")), "flower spider");
        h.assertTrue(dropsFor(h, EntityType.SKELETON, "underworld_highlands", 60).equals(List.of("nm_brittle_bone")), "highland skeleton");
        h.assertTrue(dropsFor(h, EntityType.CREEPER, "underworld_underhell", 80).equals(List.of("nm_blast_dust", "nm_cinder_resin")),
                "underhell creeper");
        h.assertTrue(dropsFor(h, EntityType.CREEPER, "underworld_highlands", 60).isEmpty(), "nothing elsewhere");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "uwLucid")
    public static void anOpenBloomGivesPetalsAtDusk(GameTestHelper h) {
        h.assertTrue(UnderworldPlants.LucidBloomBlock.petals(13000) && !UnderworldPlants.LucidBloomBlock.petals(6000), "the hours");
        var bloom = UnderworldBlocks.LUCID_BLOOM.get().defaultBlockState();
        h.setBlock(SPOT.below(), Blocks.GRASS_BLOCK);
        h.setBlock(SPOT, bloom);
        var drops = Block.getDrops(h.getBlockState(SPOT), h.getLevel(), h.absolutePos(SPOT), null);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(UnderworldBlocks.LUCID_SEEDS.get()), "it gives seeds, got " + drops);
        var upper = bloom.setValue(UnderworldPlants.LucidBloomBlock.HALF, DoubleBlockHalf.UPPER);
        h.assertTrue(Block.getDrops(upper, h.getLevel(), h.absolutePos(SPOT.above()), null).isEmpty(), "none from the top");
        h.succeed();
    }

    private static ServerPlayer join(GameTestHelper h, String name) {
        var server = h.getLevel().getServer();
        ServerPlayer player = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var channel = new io.netty.channel.embedded.EmbeddedChannel();
        channel.pipeline().addLast("packet_handler", conn);
        channel.pipeline().fireChannelActive();
        channel.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, player);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 spot = Vec3.atBottomCenterOf(h.absolutePos(SPOT));
        player.teleportTo(spot.x, spot.y, spot.z);
        return player;
    }

    private static void eat(ServerPlayer player, Item item) {
        ItemStack stack = new ItemStack(item);
        item.finishUsingItem(stack, player.level(), player);
    }

    @GameTest(template = "empty", batch = "uwSanityItems")
    public static void foodsAndHeartsGiveTheMindBack(GameTestHelper h) {
        ServerPlayer player = join(h, "btcf_mind");
        try {
            h.assertTrue(UnderworldSanity.capacity(player) == 2000.0 && UnderworldSanity.get(player) == 2000.0, "whole at first");
            UnderworldSanity.set(player, 100.0);
            eat(player, UnderworldBlocks.LUCID_FRUIT.get());
            h.assertTrue(UnderworldSanity.get(player) == 300.0 && !UnderworldSanity.ready(player), "a tenth back, then a wait");
            eat(player, UnderworldBlocks.CLARITY_DRAUGHT.get());
            h.assertTrue(UnderworldSanity.get(player) == 300.0, "nothing while waiting");
            eat(player, UnderworldBlocks.MYCELIAL_HEART.get());
            h.assertTrue(UnderworldSanity.level(player) == 0, "the second heart cannot go first");
            eat(player, UnderworldBlocks.VERDANT_HEART.get());
            eat(player, UnderworldBlocks.MYCELIAL_HEART.get());
            h.assertTrue(UnderworldSanity.capacity(player) == 3000.0 && UnderworldSanity.get(player) == 1300.0, "wider, and 500 each");
            h.succeed();
        } finally {
            player.server.getPlayerList().remove(player);
        }
    }

    @GameTest(template = "empty", batch = "uwSanityDrain")
    public static void theUnderworldWearsItAwayAndATorchHelps(GameTestHelper h) {
        ServerLevel under = h.getLevel().getServer().getLevel(UnderworldTravel.UNDERWORLD);
        Player player = h.makeMockPlayer();
        Vec3 spot = Vec3.atBottomCenterOf(h.absolutePos(SPOT));
        player.setPos(spot.x, spot.y, spot.z);
        double open = UnderworldSanity.drainPerTick(player);
        h.assertTrue(open > 0.0 && !UnderworldSanity.torchNear(player), "it drains, " + open);
        h.setBlock(SPOT.offset(2, -1, 0), Blocks.STONE);
        h.setBlock(SPOT.offset(2, 0, 0), UnderworldBlocks.SOUL_TORCH.get());
        h.assertTrue(UnderworldSanity.torchNear(player), "the torch is found");
        double lit = UnderworldSanity.drainPerTick(player);
        h.assertTrue(lit < open, "less by a torch: " + lit + " < " + open);
        h.assertTrue(under != null, "the dimension exists");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "uwSanityBelow", timeoutTicks = 600)
    public static void downThereItFallsAndHurtsAtTheEnd(GameTestHelper h) {
        var server = h.getLevel().getServer();
        ServerLevel under = server.getLevel(UnderworldTravel.UNDERWORLD);
        ServerPlayer player = join(h, "btcf_deep");
        BlockPos top = UnderworldTravel.surface(under, 3200, 3200);
        player.teleportTo(under, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, 0.0F, 0.0F);
        // nothing else may hurt it, so lost health is the mind's doing
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 1));
        UnderworldSanity.set(player, 0.0);
        float before = player.getHealth();
        double[] start = {UnderworldSanity.get(player)};
        int[] ticks = {0};
        h.onEachTick(() -> {
            // a placed player is not ticked by the server on its own
            // the first 60 ticks a fresh player cannot be hurt at all
            if (ticks[0] < 110) {
                // the level already counts its ticks; only the parts the connection would run are missing
                player.tick();
                player.doTick();
                ticks[0]++;
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(ticks[0] >= 110, "still ticking");
            h.assertTrue(player.getHealth() < before, "it hurts, health " + player.getHealth() + " of " + before + " in " + player.level().dimension().location()
                    + " sanity " + UnderworldSanity.get(player));
            server.getPlayerList().remove(player);
        });
    }
}
