package io.github.neworangecatfish.btcf.fx;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * BTW's effect system (BTWEffectManager, world events 2222 to 2295) for the server side: {@link #play} tells every player near the
 * point to show the particles and sounds of an effect. The ids are BTW's. The client side is {@code fx.client.FxClient}.
 */
public final class BtcfFx {
    private BtcfFx() {}

    public static final int ANIMAL_BIRTHING = 2222;
    public static final int SAW_DAMAGE = 2223;
    public static final int GHAST_SCREAM = 2225;
    public static final int BURP = 2226;
    public static final int FIRE_FIZZ = 2227;
    public static final int GHAST_MOAN = 2228;
    public static final int MINING_CHARGE_EXPLOSION = 2229;
    public static final int HOPPER_EJECT_XP = 2230;
    public static final int ITEM_COLLECTION_POP = 2231;
    public static final int XP_EJECT_POP = 2232;
    public static final int HOPPER_CLOSE = 2233;
    public static final int REDSTONE_CLICK = 2234;
    public static final int MECHANICAL_DEVICE_EXPLODE = 2235;
    public static final int DYNAMITE_FUSE = 2237;
    public static final int LOW_PITCH_CLICK = 2238;
    public static final int WOLF_HURT = 2239;
    public static final int CHICKEN_HURT = 2240;
    public static final int BLOCK_DISPENSER_SMOKE = 2241;
    public static final int COW_REGEN_MILK = 2253;
    public static final int COW_MILKING = 2254;
    public static final int COW_TO_MOOSHROOM = 2255;
    public static final int WOLF_HOWL = 2256;
    public static final int WOLF_TO_DIRE_WOLF = 2257;
    public static final int CREEPER_SNIP = 2258;
    public static final int SHEEP_REGROW_WOOL = 2261;
    public static final int SQUID_TENTACLE_FLING = 2262;
    public static final int REMOVE_STUMP = 2267;
    public static final int SMOLDERING_LOG_FALL = 2276;
    public static final int SMOLDERING_LOG_EXPLOSION = 2277;
    public static final int WATER_EVAPORATION = 2278;
    public static final int LIGHTNING_STRIKE = 2280;
    public static final int FLAMING_NETHERRACK_FALL = 2281;
    public static final int CACTUS_EXPLOSION = 2282;
    public static final int ANIMAL_EATING = 2283;
    public static final int WOLF_EATING = 2284;
    public static final int FAILED_EATING = 2285;
    public static final int SOUL_SPREAD = 2286;
    public static final int POSSESSION_COMPLETE = 2287;
    public static final int INFUSION = 2288;
    public static final int LOG_STRIP = 2290;
    public static final int DIRT_TILLING = 2291;
    public static final int GLOOM_BITES = 2292;
    public static final int IRON_DOOR = 2293;
    public static final int WOOD_DOOR = 2295;
    /** Ours, past BTW's range: the millstone starts a grind (BTW emitMillingParticles on power-on); data 0 jammed, 1 grinding, 4 netherrack. */
    public static final int MILLSTONE_GRIND = 2296;

    public static final int NETHER_GROTH_SPORES = 2224;
    public static final int BLOCK_PLACE = 2236;
    public static final int COMPANION_CUBE_DEATH = 2242;
    public static final int POSSESSED_CHICKEN_EXPLOSION = 2243;
    public static final int ENDERMAN_COLLECT_BLOCK = 2244;
    public static final int ENDERMAN_CONVERT_BLOCK = 2245;
    public static final int ENDERMAN_PLACE_BLOCK = 2246;
    public static final int ENDERMAN_CHANGE_DIMENSION = 2247;
    public static final int SOUL_URN_SHATTER = 2248;
    public static final int MELON_EXPLODE = 2249;
    public static final int PUMPKIN_EXPLODE = 2250;
    public static final int GOURD_IMPACT_SOUND = 2251;
    public static final int DESTROY_BLOCK_RESPECT_PARTICLES = 2252;
    public static final int POSSESSED_PIG_TRANSFORMATION = 2259;
    public static final int POSSESSED_VILLAGER_TRANSFORMATION = 2260;
    public static final int CREATE_SNOW_GOLEM = 2263;
    public static final int CREATE_IRON_GOLEM = 2264;
    public static final int TOSS_THE_MILK = 2265;
    public static final int APPLY_DUNG_TO_WOLF = 2266;
    public static final int SHAFT_RIPPED_OFF = 2268;
    public static final int STONE_RIPPED_OFF = 2269;
    public static final int GRAVEL_RIPPED_OFF = 2270;
    public static final int WOOD_BLOCK_DESTROYED = 2271;
    public static final int BLOCK_DESTROYED_WITH_IMPROPER_TOOL = 2272;
    public static final int POSSESSED_SQUID_TRANSFORMATION = 2273;
    public static final int APPLY_MORTAR = 2274;
    public static final int LOOSE_BLOCK_STUCK_TO_MORTAR = 2275;
    public static final int CREATE_WITHER = 2279;
    public static final int BLOCK_CONVERT = 2289;
    public static final int BLOCK_BREAK = 2294;

    /** The data int of the block effects: the block state's registry id (the effect only needs its sounds and break particles). */
    public static int blockData(net.minecraft.world.level.block.state.BlockState state) {
        return net.minecraft.world.level.block.Block.getId(state);
    }

    /** Players within this many blocks see and hear an effect (the wolf howl carries further). */
    public static final double RANGE = 64.0;
    public static final double HOWL_RANGE = 256.0;

    private static final String PROTOCOL = "1";
    private static SimpleChannel channel;

    public record Message(int id, double x, double y, double z, int data) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(id);
            buf.writeDouble(x);
            buf.writeDouble(y);
            buf.writeDouble(z);
            buf.writeVarInt(data);
        }

        static Message decode(FriendlyByteBuf buf) {
            return new Message(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt());
        }
    }

    static synchronized void register() {
        if (channel != null) {
            return;
        }
        channel = NetworkRegistry.newSimpleChannel(new ResourceLocation(BtcfInfo.MOD_ID, "fx"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
        channel.messageBuilder(Message.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Message::encode)
                .decoder(Message::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.neworangecatfish.btcf.fx.client.FxClient.play(msg));
                    ctx.get().setPacketHandled(true);
                })
                .add();
    }

    /** Shows an effect at a point to the players near it. */
    public static void play(Level level, int id, double x, double y, double z, int data) {
        if (channel == null || !(level instanceof ServerLevel server)) {
            return;
        }
        double range = id == WOLF_HOWL ? HOWL_RANGE : RANGE;
        channel.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(x, y, z, range, server.dimension())), new Message(id, x, y, z, data));
    }

    public static void play(Level level, int id, BlockPos pos, int data) {
        play(level, id, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, data);
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void common(FMLCommonSetupEvent event) {
            event.enqueueWork(BtcfFx::register);
        }
    }
}
