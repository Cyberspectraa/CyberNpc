package com.cyberspectraa.cybernpc.entity;

import com.cyberspectraa.cybernpc.building.BuildingPointType;
import com.cyberspectraa.cybernpc.building.BuildingSavedData;
import com.cyberspectraa.cybernpc.town.NpcRoutineData;
import com.cyberspectraa.cybernpc.ward.WardBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.entity.BedBlockEntity;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;

/** Stagger searches across NPCs. Read the bed entities in loaded chunks, never a volume of blocks. */
final class AutoBedClaim {
    private static final int RADIUS = 96;
    private static final int INTERVAL = 200;

    private AutoBedClaim() {}

    static void tick(CyberNpcEntity npc, ServerLevel level, WardBounds area, @Nullable BlockPos skip) {
        if (npc.isSleeping() || !NpcRoutineData.eligible(npc)) return;
        int offset = Math.floorMod(npc.getId(), 40);
        if (npc.tickCount < 1 + offset || (npc.tickCount - 1 - offset) % INTERVAL != 0) return;
        NpcRoutineData data = NpcRoutineData.get(level);
        var current = data.routine(level, npc.getUUID());
        if (current != null && current.bed() != null) {
            BlockPos head = current.bed();
            if (!current.automaticBed() || !level.hasChunkAt(head)) return;
            var state = level.getBlockState(head);
            if (state.getBlock() instanceof BedBlock) {
                BlockPos foot = head.relative(state.getValue(BedBlock.FACING).getOpposite());
                // Do not forget a bed spanning a temporarily unloaded chunk.
                if (!level.hasChunkAt(foot)) return;
                if (head.equals(NpcRoutineData.bedHead(level, head)) && TownWalk.bedInside(npc, head)
                        && !reserved(level, head, foot)) return;
            }
            data.clear(level, npc.getUUID(), head, true);
        }

        BlockPos origin = npc.blockPosition();
        BlockPos work = current == null ? null : current.work();
        BlockPos best = null;
        double score = Double.POSITIVE_INFINITY;
        int minX = Math.max(area.west(), origin.getX() - RADIUS) >> 4;
        int maxX = Math.min(area.east() - 1, origin.getX() + RADIUS) >> 4;
        int minZ = Math.max(area.north(), origin.getZ() - RADIUS) >> 4;
        int maxZ = Math.min(area.south() - 1, origin.getZ() + RADIUS) >> 4;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entry : chunk.getBlockEntities().entrySet()) {
                    if (!(entry.getValue() instanceof BedBlockEntity)) continue;
                    BlockPos head = entry.getKey();
                    if (!area.contains(head.getX(), head.getZ()) || head.equals(skip)
                            || head.distSqr(origin) > RADIUS * RADIUS) continue;
                    double distance = head.distSqr(origin);
                    if (work != null && area.contains(work.getX(), work.getZ())) distance += head.distSqr(work) * 0.5;
                    if (distance >= score || data.claimedByOther(level, head, npc.getUUID())) continue;
                    var state = level.getBlockState(head);
                    if (!(state.getBlock() instanceof BedBlock) || state.getValue(BedBlock.PART) != BedPart.HEAD
                            || state.getValue(BedBlock.OCCUPIED) || !head.equals(NpcRoutineData.bedHead(level, head))) continue;
                    BlockPos foot = head.relative(state.getValue(BedBlock.FACING).getOpposite());
                    if (!area.contains(foot.getX(), foot.getZ()) || level.getBlockState(foot).getValue(BedBlock.OCCUPIED)
                            || reserved(level, head, foot) || !canApproach(level, area, head, foot)) continue;
                    best = head.immutable();
                    score = distance;
                }
            }
        }
        if (best != null) data.claimFreeBed(level, npc.getUUID(), best);
    }

    private static boolean reserved(ServerLevel level, BlockPos head, BlockPos foot) {
        var pois = level.getPoiManager();
        if (pois.getType(head).isPresent() && pois.getFreeTickets(head) == 0) return true;
        for (var player : level.getServer().getPlayerList().getPlayers()) {
            BlockPos spawn = player.getRespawnPosition();
            if (level.dimension().equals(player.getRespawnDimension())
                    && (head.equals(spawn) || foot.equals(spawn))) return true;
        }
        var building = BuildingSavedData.get(level).getBuildingAt(level.dimension(), head);
        if (building != null && building.points().stream().anyMatch(p -> p.type() == BuildingPointType.BED
                && (head.equals(p.pos()) || foot.equals(p.pos())))) return true;
        return !level.getEntitiesOfClass(CyberNpcEntity.class, new AABB(head).inflate(48, 16, 48),
                other -> other.getNpcType() == NpcType.WILD && head.equals(other.getClaimedBedPos())).isEmpty();
    }

    private static boolean canApproach(ServerLevel level, WardBounds area, BlockPos head, BlockPos foot) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (space(level, area, head.relative(dir), foot) || space(level, area, foot.relative(dir), head))
                return true;
        }
        return false;
    }

    private static boolean space(ServerLevel level, WardBounds area, BlockPos side, BlockPos otherHalf) {
        return !side.equals(otherHalf) && area.contains(side.getX(), side.getZ())
                && (TownWalk.floor(level, side) || TownWalk.floor(level, side.above()) || TownWalk.floor(level, side.below()));
    }
}
