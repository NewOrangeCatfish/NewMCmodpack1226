package io.github.neworangecatfish.oat.hiding;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Properties;

import io.github.neworangecatfish.oat.base.OatSwitches;
import io.github.neworangecatfish.oat.mixin.hiding.entities.EntityRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.extensions.IForgeBlockEntity;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;

/**
 * For each thing the game draws: the box its picture stays inside, or "never hide this". Anything not understood is never
 * hidden. The measuring check (HidingCheck) compares these boxes with what the game really draws.
 */
public final class Boxes {
    /** A resource or mod pack can list things here that must always be drawn. */
    static final TagKey<EntityType<?>> ALWAYS_DRAWN_ENTITIES =
            TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("oat", "always_drawn"));
    static final TagKey<BlockEntityType<?>> ALWAYS_DRAWN_BLOCK_ENTITIES =
            TagKey.create(Registries.BLOCK_ENTITY_TYPE, new ResourceLocation("oat", "always_drawn"));

    /**
     * Big machines whose renderers ask to be drawn even from unseen parts of the world. Each of these declares a render box
     * that covers what it draws (read in the mods' own code, checked by the measuring run). Matched by class name, so that
     * OAT does not need those mods.
     */
    private static final String[] MACHINES = {
            "com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity",
            "com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity",
            "com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity",
            "com.simibubi.create.content.kinetics.belt.BeltBlockEntity",
            "com.simibubi.create.content.fluids.tank.FluidTankBlockEntity",
            "com.simibubi.create.content.trains.display.FlapDisplayBlockEntity",
            "slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity",
            "mekanism.common.tile.prefab.TileEntityMultiblock",
    };
    private static final String DRAGON = "com.github.alexthe666.iceandfire.entity.EntityDragonBase";

    private static final Map<Class<?>, Boolean> MACHINE_CLASSES = new IdentityHashMap<>();
    private static final Map<Class<?>, Boolean> DRAGON_CLASSES = new IdentityHashMap<>();

    private Boxes() {}

    private static boolean isA(Map<Class<?>, Boolean> cache, Class<?> type, String... names) {
        return cache.computeIfAbsent(type, t -> {
            for (Class<?> c = t; c != null; c = c.getSuperclass()) {
                for (String name : names) {
                    if (c.getName().equals(name)) {
                        return true;
                    }
                }
            }
            return false;
        });
    }

    /** Things that show up even from behind a wall, or draw far outside their box. Asked every frame, so kept cheap. */
    public static boolean alwaysDrawn(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        Entity eye = mc.getCameraEntity();
        if (e instanceof Player || e == eye || eye != null && (e.hasIndirectPassenger(eye) || eye.hasIndirectPassenger(e))) {
            return true;
        }
        if (mc.shouldEntityAppearGlowing(e) || e.isCustomNameVisible() || e.hasCustomOutlineRendering(mc.player)) {
            return true;
        }
        // Leads, fishing lines, crystal and guardian beams reach past the box.
        if (e instanceof Mob mob && mob.getLeashHolder() != null || e instanceof FishingHook || e instanceof EndCrystal
                || e instanceof Guardian guardian && guardian.hasActiveAttackTarget() || e instanceof Shulker) {
            return true;
        }
        return e.getType().is(ALWAYS_DRAWN_ENTITIES);
    }

    /**
     * How far each kind of mob draws from where it stands, at its normal size: sideways (whichever way it faces), below and
     * above. Written by the zoo scene of the check from what each renderer really draws (oat/tools/write_reach.py). A kind
     * that is not listed is never hidden: a long tail or neck reaching past the hitbox cannot be guessed.
     */
    private static final Map<String, double[]> REACH = loadReach();
    /** Added on every side for movements the measuring did not catch. */
    private static final double PAD = 0.4;

    private static Map<String, double[]> loadReach() {
        Properties p = new Properties();
        try (InputStream in = Boxes.class.getResourceAsStream("/oat/hiding/reach.properties")) {
            if (in != null) {
                p.load(in);
            }
        } catch (IOException e) {
            LogManager.getLogger("oat").error("hiding: cannot read the measured sizes, no mob is hidden", e);
        }
        Map<String, double[]> out = new HashMap<>();
        for (String id : p.stringPropertyNames()) {
            String[] v = p.getProperty(id).split(",");
            out.put(id, new double[] {Double.parseDouble(v[0]), Double.parseDouble(v[1]), Double.parseDouble(v[2])});
        }
        return out;
    }

    public static boolean isDragon(Entity e) {
        return isA(DRAGON_CLASSES, e.getClass(), DRAGON);
    }

    /** Whether this kind of thing may be hidden at all, given its measured size. */
    public static boolean candidate(Entity e) {
        // Arrows and other shots are cheap to draw and fly fast; other mods' things that are not creatures can draw anywhere.
        if (e.noCulling || e instanceof Projectile || e instanceof EyeOfEnder) {
            return false;
        }
        if (!(e instanceof LivingEntity || e instanceof ItemEntity)) {
            ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
            return id != null && id.getNamespace().equals("minecraft");
        }
        return true;
    }

    /** The box, grown to hold this and the previous tick's picture. Null: never hide it. */
    public static AABB entity(Entity e) {
        boolean dragon = isDragon(e);
        if (dragon ? !OatSwitches.on("hiding.dragons") : !candidate(e)) {
            return null;
        }
        // Dying, sleeping, swimming, digging and the like turn or stretch the model past what was measured.
        if (e instanceof LivingEntity living && (living.deathTime > 0
                || !dragon && e.getPose() != Pose.STANDING && e.getPose() != Pose.CROUCHING)) {
            return null;
        }
        AABB box;
        if (dragon) {
            // Wings, neck and tail reach far past a dragon's hitbox; the check measures every age and pose against this.
            box = e.getBoundingBox().inflate(3 + 2.5 * Math.max(e.getBbWidth(), e.getBbHeight()));
        } else if (e instanceof HangingEntity) {
            box = e.getBoundingBox().inflate(PAD);
        } else {
            double[] r = REACH.get(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(e.getType())));
            if (r == null) {
                return null;
            }
            // Big slimes and the like; small and young ones keep the full size.
            double scale = Math.max(1, Math.max(e.getBbWidth() / e.getType().getWidth(), e.getBbHeight() / e.getType().getHeight()));
            float shadow = ((EntityRendererAccessor) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e))
                    .oat$shadowRadius();
            // An armour stand's arms can be posed any way.
            double pad = e instanceof ArmorStand ? 1.2 : PAD;
            double side = Math.max(r[0] * scale, shadow) + pad;
            double below = Math.max(r[1] * scale, shadow) + pad;
            box = new AABB(e.getX() - side, e.getY() - below, e.getZ() - side, e.getX() + side, e.getY() + r[2] * scale + pad,
                    e.getZ() + side);
        }
        box = box.minmax(box.move(e.xo - e.getX(), e.yo - e.getY(), e.zo - e.getZ()));
        if (e.isOnFire()) {
            box = box.expandTowards(0, 0.5 + 0.5 * e.getBbHeight(), 0);
        }
        return box;
    }

    /** Null: never hide it. */
    @SuppressWarnings("unchecked")
    public static <T extends BlockEntity> AABB blockEntity(T be) {
        BlockEntityRenderer<T> renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(be);
        if (renderer == null || BuiltInRegistries.BLOCK_ENTITY_TYPE.wrapAsHolder(be.getType()).is(ALWAYS_DRAWN_BLOCK_ENTITIES)
                || be.hasCustomOutlineRendering(Minecraft.getInstance().player)) {
            return null;
        }
        if (renderer.shouldRenderOffScreen(be) && !(isA(MACHINE_CLASSES, be.getClass(), MACHINES) && OatSwitches.on("hiding.machines"))) {
            return null;
        }
        BlockPos pos = be.getBlockPos();
        AABB cube = new AABB(pos);
        // Forge's own box for vanilla chests is three blocks wide, and it has no box at all for signs, banners and skulls.
        if (be instanceof ChestBlockEntity || be instanceof EnderChestBlockEntity) {
            return cube.inflate(0.25).expandTowards(0, 0.75, 0);
        }
        if (be instanceof SignBlockEntity) {
            return cube.inflate(0.5);
        }
        if (be instanceof SkullBlockEntity) {
            // a dragon head sticks far out of its block
            return cube.inflate(0.85);
        }
        if (be instanceof PistonMovingBlockEntity) {
            // the block being pushed is drawn up to a whole block away from here
            return cube.inflate(1.25);
        }
        if (be instanceof BannerBlockEntity) {
            return cube.inflate(0.5).expandTowards(0, 1, 0).expandTowards(0, -1, 0);
        }
        AABB declared = be.getRenderBoundingBox();
        if (declared == IForgeBlockEntity.INFINITE_EXTENT_AABB || declared.hasNaN() || declared.getSize() > 64) {
            return null;
        }
        return cube.minmax(declared).inflate(0.5).expandTowards(0, 0.5, 0);
    }
}
