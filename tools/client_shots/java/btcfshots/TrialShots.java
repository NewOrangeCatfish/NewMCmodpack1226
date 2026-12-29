package btcfshots;

import io.github.neworangecatfish.btcf.endfight.EndFightController;
import io.github.neworangecatfish.btcf.endfight.EndFightData;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The End fight seen from the server, for the screenshot driver. NOT part of the mod (see ClientShots).
 * {@code trial log <seconds>}: every so many seconds, the phase and each boss: where it is, whether it flies, how much
 * stands above it, and whether the player could shoot it from where they stand. 0 stops.
 * {@code trial bot <on|off>}: once a second the player shoots a real arrow at every boss they have a clear line to, so a
 * boss hidden behind the island is not hit. {@code trial surface <x> <z>}: stands the player on the ground there. While
 * either is on, a player falling into the void is put back on the island.
 * With more than one player (two clients): {@code bot} and {@code surface} take a player name as an optional last word
 * (without it the bot shoots for every player in the End, and surface moves the host). {@code trial state} prints the
 * trial's data, every boss (corpses too), the eggs on the exit portal and each player's health and experience.
 */
@Mod.EventBusSubscriber(modid = "btcf", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TrialShots {
    private static final double BOW_RANGE = 96;
    private static volatile int logEvery;
    private static volatile boolean bot;
    private static volatile String shooter;
    private static int ticks;

    private TrialShots() {}

    static boolean run(Minecraft mc, String arg) {
        String[] a = arg.split(" ");
        MinecraftServer server = mc.getSingleplayerServer();
        switch (a[0]) {
            case "log" -> logEvery = (int) (Double.parseDouble(a[1]) * 20);
            case "bot" -> {
                bot = a[1].equals("on");
                shooter = a.length > 2 ? a[2] : null;
            }
            case "state" -> server.execute(() -> state(server));
            case "surface" -> server.execute(() -> {
                ServerPlayer p = a.length > 3 ? server.getPlayerList().getPlayerByName(a[3])
                        : server.getPlayerList().getPlayers().get(0);
                ServerLevel level = p.serverLevel();
                int x = Integer.parseInt(a[1]);
                int z = Integer.parseInt(a[2]);
                level.getChunk(x >> 4, z >> 4);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                p.teleportTo(level, x + 0.5, y, z + 0.5, p.getYRot(), p.getXRot());
                System.out.println("TRIAL surface " + x + " " + y + " " + z);
            });
            default -> System.out.println("TRIAL unknown " + arg);
        }
        return true;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || (logEvery <= 0 && !bot)) {
            return;
        }
        ticks++;
        MinecraftServer server = e.getServer();
        ServerLevel end = server.getLevel(Level.END);
        if (end == null || server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        List<Entity> bosses = bosses(end);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.level() != end || !player.isAlive()) {
                continue;
            }
            // Resistance does not stop the void: a player knocked off is put back on the island before it kills.
            if (player.getY() < 20) {
                int y = end.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 6);
                player.teleportTo(end, 0.5, y, 6.5, player.getYRot(), player.getXRot());
                player.fallDistance = 0;
                System.out.println("TRIAL player fell, back to the island " + player.getScoreboardName());
            }
            if (bot && ticks % 20 == 0 && (shooter == null || shooter.equals(player.getScoreboardName()))) {
                for (Entity boss : bosses) {
                    shoot(end, player, boss);
                }
            }
            if (logEvery > 0 && ticks % logEvery == 0) {
                log(end, player, bosses);
            }
        }
    }

    private static void state(MinecraftServer server) {
        ServerLevel end = server.getLevel(Level.END);
        EndFightData data = EndFightData.get(server);
        var machine = data.machine();
        System.out.println("TRIAL state phase=" + machine.phase() + " killed=" + machine.killedMask() + " empty=" + machine.emptyTicks()
                + " tracked=" + data.dragons() + " pending=" + io.github.neworangecatfish.btcf.endfight.ElementalAttacks.pendingCount()
                + " bars=" + EndFightController.barCount() + " defeated=" + io.github.neworangecatfish.btcf.spawn.WorldProgressData.get(server).dragonDefeated);
        for (Entity e : end.getAllEntities()) {
            var element = EndFightController.elementOf(e);
            if (element != null || e instanceof EnderDragon) {
                System.out.println(String.format(Locale.ROOT, "TRIAL state boss %s %.0f %.0f %.0f hp=%.0f alive=%b uuid=%s",
                        element == null ? "ENDER" : element.name(), e.getX(), e.getY(), e.getZ(),
                        e instanceof LivingEntity l ? l.getHealth() : 0, e.isAlive(), e.getUUID()));
            }
        }
        StringBuilder eggs = new StringBuilder();
        for (int y = 40; y < 100; y++) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    BlockPos q = new BlockPos(x, y, z);
                    if (end.hasChunkAt(q) && end.getBlockState(q).is(net.minecraft.world.level.block.Blocks.DRAGON_EGG)) {
                        eggs.append(' ').append(q.toShortString());
                    }
                }
            }
        }
        System.out.println("TRIAL state eggs:" + eggs);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            StringBuilder won = new StringBuilder();
            for (var adv : server.getAdvancements().getAllAdvancements()) {
                String id = adv.getId().toString();
                if (id.startsWith("btcf") && adv.getDisplay() != null && p.getAdvancements().getOrStartProgress(adv).isDone()
                        && (id.contains("end") || id.contains("dragon"))) {
                    won.append(' ').append(id);
                }
            }
            System.out.println("TRIAL state player " + p.getScoreboardName() + " " + p.level().dimension().location() + " "
                    + p.blockPosition().toShortString() + " hp=" + p.getHealth() + " xp=" + p.totalExperience + " lvl=" + p.experienceLevel
                    + " alive=" + p.isAlive() + " won:" + won);
        }
    }

    private static List<Entity> bosses(ServerLevel end) {
        List<Entity> out = new ArrayList<>();
        for (Entity e : end.getAllEntities()) {
            if (e.isAlive() && (EndFightController.elementOf(e) != null || e instanceof EnderDragon)
                    && !(e instanceof LivingEntity l && l.getHealth() <= 0)) {
                out.add(e);
            }
        }
        return out;
    }

    /** Where an arrow would have to go: the middle of the body, or for the Ender Dragon its head. */
    private static Vec3 aim(Entity boss) {
        if (boss instanceof EnderDragon d) {
            return d.head.getBoundingBox().getCenter();
        }
        return boss.getBoundingBox().getCenter();
    }

    private static boolean sight(ServerLevel end, ServerPlayer player, Vec3 to) {
        Vec3 from = player.getEyePosition();
        return from.distanceTo(to) <= BOW_RANGE && end.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    private static void shoot(ServerLevel end, ServerPlayer player, Entity boss) {
        Vec3 to = aim(boss);
        if (!sight(end, player, to)) {
            return;
        }
        Vec3 from = player.getEyePosition();
        double flight = from.distanceTo(to) / 3.0;
        // lead the target and lift the shot by the fall of an arrow (0.05 per tick squared)
        Vec3 lead = to.add(boss.getDeltaMovement().scale(flight)).add(0, 0.025 * flight * flight, 0);
        Vec3 dir = lead.subtract(from).normalize();
        Arrow arrow = new Arrow(end, player);
        arrow.setPos(from.x + dir.x, from.y + dir.y, from.z + dir.z);
        arrow.shoot(dir.x, dir.y, dir.z, 3.0F, 0.0F);
        arrow.setBaseDamage(12.0);
        arrow.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
        end.addFreshEntity(arrow);
    }

    private static void log(ServerLevel end, ServerPlayer player, List<Entity> bosses) {
        var machine = EndFightData.get(end.getServer()).machine();
        System.out.println(String.format(Locale.ROOT, "TRIAL t=%d phase=%s killed=%d tracked=%d player %s %.0f %.0f %.0f hp=%.0f bosses=%d",
                end.getGameTime(), machine.phase(), machine.killedMask(), EndFightData.get(end.getServer()).dragons().size(),
                player.getScoreboardName(), player.getX(), player.getY(), player.getZ(), player.getHealth(), bosses.size()));
        for (Entity boss : bosses) {
            var element = EndFightController.elementOf(boss);
            CompoundTag tag = boss.saveWithoutId(new CompoundTag());
            int above = 0;
            BlockPos.MutableBlockPos q = boss.blockPosition().mutable();
            for (int y = Math.max(0, (int) Math.ceil(boss.getBoundingBox().maxY)); y < 128; y++) {
                if (!end.getBlockState(q.setY(y)).isAir()) {
                    above++;
                }
            }
            Entity target = boss instanceof Mob m ? m.getTarget() : null;
            LivingEntity l = boss instanceof LivingEntity living ? living : null;
            System.out.println(String.format(Locale.ROOT,
                    "TRIAL   %s %.0f %.0f %.0f v %.2f %.2f %.2f fly=%b hover=%b ground=%b sleep=%b target=%s hp=%.0f above=%d sight=%b far=%.0f ticking=%b",
                    element == null ? "ENDER" : element.name(), boss.getX(), boss.getY(), boss.getZ(),
                    boss.getDeltaMovement().x, boss.getDeltaMovement().y, boss.getDeltaMovement().z,
                    tag.getBoolean("Flying"), tag.getBoolean("Hovering"), boss.onGround(), tag.getBoolean("Sleeping"),
                    target == null ? "none" : target.getType().toShortString(), l == null ? 0 : l.getHealth(), above,
                    sight(end, player, aim(boss)), boss.position().distanceTo(player.position()),
                    end.isPositionEntityTicking(boss.blockPosition())));
        }
    }
}
