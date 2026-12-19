package io.github.neworangecatfish.btcf.locator;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/**
 * Runs the flights of thrown piles. BTW makes each one an entity with client particles; here the server moves a
 * {@link PileFlight} and sends the particles. Flights are not saved: they last 10 to 20 seconds.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PileTracers {
    private static final List<Tracer> ACTIVE = new ArrayList<>();
    private static final Vector3f PURPLE = new Vector3f(0.67F, 0.54F, 0.84F);

    private PileTracers() {}

    /** One flight. {@code bounds} is the fortress box a soul sand pile reports when it flies inside. */
    public record Tracer(ResourceKey<Level> dimension, PileFlight flight, int color, boolean soul, BoundingBox bounds, boolean[] reported) {}

    public static void add(ServerLevel level, PileFlight flight, int color, boolean soul, BoundingBox bounds) {
        ACTIVE.add(new Tracer(level.dimension(), flight, color, soul, bounds, new boolean[1]));
    }

    public static int activeCount() {
        return ACTIVE.size();
    }

    /** Copy of the running tracers (tests). */
    public static List<Tracer> snapshot() {
        return new ArrayList<>(ACTIVE);
    }

    public static void clear() {
        ACTIVE.clear();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        Iterator<Tracer> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Tracer t = it.next();
            ServerLevel level = event.getServer().getLevel(t.dimension());
            if (level == null || step(level, t)) it.remove();
        }
    }

    /** One tick of one tracer. Returns true when it is finished. Public for the tests. */
    public static boolean step(ServerLevel level, Tracer t) {
        PileFlight f = t.flight();
        boolean done = f.tick();
        if (t.bounds() != null && !t.reported()[0] && t.bounds().isInside(BlockPos.containing(f.x, f.y, f.z))) {
            t.reported()[0] = true;
            BtcfAdvancementApi.fireNear(level, BlockPos.containing(f.tx, f.ty, f.tz), 32.0, "locate_fortress_bounds_with_pile", Map.of());
        }
        if (!done) particles(level, t);
        return done;
    }

    private static void particles(ServerLevel level, Tracer t) {
        PileFlight f = t.flight();
        if (t.soul()) {
            level.sendParticles(ParticleTypes.SOUL, f.x, f.y, f.z, 2, 0.2, 0.2, 0.2, 0.01);
            level.sendParticles(ParticleTypes.SMOKE, f.x, f.y, f.z, 2, 0.2, 0.2, 0.2, 0.01);
            return;
        }
        float r = (t.color() >> 16 & 0xFF) / 255.0F, g = (t.color() >> 8 & 0xFF) / 255.0F, b = (t.color() & 0xFF) / 255.0F;
        for (int i = 0; i < 4; i++) {
            float shade = 0.7F + level.random.nextFloat() * 0.3F;
            if (f.absolute) shade /= 2.0F;
            Vector3f c = f.absolute && level.random.nextInt(16) == 0 ? PURPLE : new Vector3f(r * shade, g * shade, b * shade);
            ParticleOptions o = new DustParticleOptions(c, 1.0F);
            level.sendParticles(o, f.x, f.y, f.z, 2, 0.2, 0.2, 0.2, 0.0);
        }
    }
}
