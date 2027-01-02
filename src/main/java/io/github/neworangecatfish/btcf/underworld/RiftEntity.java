package io.github.neworangecatfish.btcf.underworld;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;

import java.util.UUID;

/**
 * A tear between two worlds (Nightmare Mode, elmi2305, MIT). A player who walks into it comes out beside its twin, which is
 * made on the first crossing: the way back is where you arrived. Nothing hurts it and it stays.
 */
public class RiftEntity extends Entity {
    /** Ticks a player who just came through is left alone. */
    private static final int COOLDOWN = 100;

    private ResourceKey<Level> destination;
    private BlockPos target;
    private UUID link;

    public RiftEntity(EntityType<? extends RiftEntity> type, Level level) {
        super(type, level);
    }

    public ResourceKey<Level> destination() {
        return destination;
    }

    public BlockPos target() {
        return target;
    }

    public UUID link() {
        return link;
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(0.0, 0.0, 0.0);
        if (level().isClientSide) {
            for (int i = 0; i < 12; i++) {
                double y = random.nextDouble() * getBbHeight();
                double width = 0.45 * Math.sin(Math.PI * y / getBbHeight());
                level().addParticle(ParticleTypes.REVERSE_PORTAL, getX() + (random.nextDouble() - 0.5) * width, getY() + y,
                        getZ() + (random.nextDouble() - 0.5) * width, 0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    public void playerTouch(Player player) {
        if (player instanceof ServerPlayer server && !server.isOnPortalCooldown()) {
            cross(server);
        }
    }

    /** Sends the player to the other end. Returns false when there is no room there. */
    public boolean cross(ServerPlayer player) {
        ServerLevel from = (ServerLevel) level();
        boolean first = destination == null;
        ResourceKey<Level> to = first ? (from.dimension() == UnderworldTravel.UNDERWORLD ? Level.OVERWORLD : UnderworldTravel.UNDERWORLD)
                : destination;
        ServerLevel there = from.getServer().getLevel(to);
        if (there == null) {
            return false;
        }
        BlockPos here = blockPosition();
        BlockPos at = first ? null : target;
        if (to == UnderworldTravel.UNDERWORLD && (at == null || !UnderworldTravel.inBlightlands(there, at.getX(), at.getZ()))) {
            at = UnderworldTravel.blightlandsLanding(there, here.getX(), here.getZ());
        } else if (at == null) {
            at = UnderworldTravel.surface(there, here.getX(), here.getZ());
        }
        if (at == null) {
            player.setPortalCooldown(COOLDOWN);
            player.displayClientMessage(Component.translatable("entity.btcf.nm_rift.no_landing"), true);
            return false;
        }
        if (link == null) {
            link = UUID.randomUUID();
        }
        there.getChunk(at.getX() >> 4, at.getZ() >> 4);
        // an end that was just loaded has no entities yet: not seeing the twin there does not mean it is gone
        boolean known = there.areEntitiesLoaded(ChunkPos.asLong(at));
        RiftEntity twin = twin(there, at);
        // only a new landing is cleared: coming back through an old rift never overwrites what was built there
        if (first && twin == null && to == UnderworldTravel.UNDERWORLD) {
            UnderworldTravel.buildLanding(there, at);
        }
        BlockPos exit = UnderworldTravel.exit(there, at);
        if (exit == null) {
            player.setPortalCooldown(COOLDOWN);
            player.displayClientMessage(Component.translatable("entity.btcf.nm_rift.blocked"), true);
            return false;
        }
        destination = to;
        target = at;
        player.stopRiding();
        player.teleportTo(there, exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5, player.getYRot(), player.getXRot());
        player.setPortalCooldown(COOLDOWN);
        player.fallDistance = 0.0F;
        // made on the first crossing, and again only if it is seen to be missing
        if (twin == null && (first || known)) {
            twin = UnderworldBlocks.RIFT.get().create(there);
            if (twin != null) {
                twin.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                twin.destination = from.dimension();
                twin.target = here;
                twin.link = link;
                there.addFreshEntity(twin);
            }
        }
        return true;
    }

    private RiftEntity twin(ServerLevel there, BlockPos at) {
        return there.getEntitiesOfClass(RiftEntity.class, new AABB(at).inflate(8.0), r -> link.equals(r.link) && r != this)
                .stream().findFirst().orElse(null);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Destination")) {
            destination = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(tag.getString("Destination")));
            target = BlockPos.of(tag.getLong("Target"));
        }
        if (tag.hasUUID("Link")) {
            link = tag.getUUID("Link");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (destination != null && target != null) {
            tag.putString("Destination", destination.location().toString());
            tag.putLong("Target", target.asLong());
        }
        if (link != null) {
            tag.putUUID("Link", link);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
