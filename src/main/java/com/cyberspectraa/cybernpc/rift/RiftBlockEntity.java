package com.cyberspectraa.cybernpc.rift;

import com.cyberspectraa.cybernpc.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import com.cyberspectraa.cybernpc.entity.CyberNpcEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Loaded anchor for local contact checks and periodic Photon effects.
 * Departure services retain authority over consent and snapshots.
 */
public final class RiftBlockEntity extends BlockEntity {
    private static final long FX_INTERVAL_TICKS = 96L;
    private static final double EFFECT_VIEW_DISTANCE_SQ = 28.0D * 28.0D;

    public RiftBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ISLAND_RIFT.get(), pos, state);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return RiftGeometry.bounds(worldPosition);
    }

    public static void serverTick(Level level, BlockPos pos,
            BlockState state, RiftBlockEntity rift) {
        if (!(level instanceof ServerLevel serverLevel)
                || !RiftGeometry.intact(level, pos)) return;

        AABB bounds = RiftGeometry.bounds(pos);
        if (serverLevel.getGameTime() % 10 == Math.floorMod(pos.asLong(), 10L)) {
            for (CyberNpcEntity npc : serverLevel.getEntitiesOfClass(CyberNpcEntity.class,
                    bounds.inflate(16), RiftEscort::active)) RiftEscort.notice(npc, pos);
        }
        for (ServerPlayer player : serverLevel.getEntitiesOfClass(ServerPlayer.class, bounds)) {
            if (RiftGeometry.intersects(level, pos, player.getBoundingBox()))
                RiftFinaleService.touch(player, pos);
        }
        for (CyberNpcEntity npc : serverLevel.getEntitiesOfClass(CyberNpcEntity.class, bounds)) {
            // Only an eligible escort approaching this Rift or an admin-armed NPC may cross.
            NpcRiftDeparture.touch(npc, pos);
        }

        if (serverLevel.getGameTime() % FX_INTERVAL_TICKS
                != Math.floorMod(pos.asLong(), FX_INTERVAL_TICKS)) return;
        boolean nearPlayer = serverLevel.players().stream().anyMatch(player ->
                player.distanceToSqr(pos.getX()+0.5, pos.getY()+2.0, pos.getZ()+0.5)
                        <= EFFECT_VIEW_DISTANCE_SQ);
        if (nearPlayer) RiftPhotonEffects.play(serverLevel, pos);
    }
}
