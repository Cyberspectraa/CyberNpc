package com.cyberspectraa.cybernpc.entity;

import com.cyberspectraa.cybernpc.building.BuildingPointType;
import com.cyberspectraa.cybernpc.building.BuildingSavedData;
import com.cyberspectraa.cybernpc.town.NpcRoutineData;
import com.cyberspectraa.cybernpc.ward.SpawnWardData;
import com.cyberspectraa.cybernpc.ward.WardBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.Set;

/** The ward supplies candidates. The routine table is the single owner of each bed head. */
final class AutoBedClaim {
    private AutoBedClaim() {}

    static boolean tick(CyberNpcEntity npc, ServerLevel level, WardBounds area, Set<BlockPos> skip) {
        if (npc.isSleeping() || !NpcRoutineData.eligible(npc)) return true;
        NpcRoutineData data = NpcRoutineData.get(level);
        var current = data.routine(level, npc.getUUID());
        if (current != null && current.bed() != null) {
            BlockPos head = current.bed();
            // Preserve manual assignments across a resize. A missing chunk is not a broken bed.
            if (!area.contains(head.getX(), head.getZ())) {
                if (!current.automaticBed()) return true;
            } else {
                if (!level.hasChunkAt(head)) return true;
                var state = level.getBlockState(head);
                if (state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD) {
                    BlockPos foot = head.relative(state.getValue(BedBlock.FACING).getOpposite());
                    if (!level.hasChunkAt(foot)) return true;
                    if (head.equals(NpcRoutineData.bedHead(level, head))
                            && (!current.automaticBed() || area.contains(foot.getX(), foot.getZ()))) return true;
                }
            }
            data.clear(level, npc.getUUID(), head, true);
        }

        BlockPos origin = npc.blockPosition();
        BlockPos work = current == null ? null : current.work();
        boolean nearWork = work != null && area.contains(work.getX(), work.getZ());
        var index = SpawnWardData.get(level).beds;
        var choices = index.candidates(level, area);
        choices.removeIf(head -> skip.contains(head) || data.claimedByOther(level, head, npc.getUUID()));
        // Try close beds first, so the common case needs just one occupancy and entity check.
        choices.sort(Comparator.comparingDouble(head ->
                head.distSqr(origin) + (nearWork ? head.distSqr(work) * 0.5 : 0.0)));
        BlockPos best = null;
        int bestRank = Integer.MAX_VALUE;
        for (BlockPos head : choices) {
            int rank = rank(level, area, head);
            if (rank >= 0 && rank < bestRank) {
                best = head;
                bestRank = rank;
                if (rank == 0) break;
            }
        }
        if (best == null || (bestRank > 0 && !index.checkedLoadedChunks())) return false;
        return data.claimFreeBed(level, npc.getUUID(), best);
    }

    private static int rank(ServerLevel level, WardBounds area, BlockPos head) {
        var pois = level.getPoiManager();
        boolean home = pois.getType(head).filter(type -> type.is(PoiTypes.HOME)).isPresent();
        if (home && pois.getFreeTickets(head) == 0) return -1;
        if (!level.getEntitiesOfClass(CyberNpcEntity.class, new AABB(head).inflate(48, 16, 48),
                other -> other.getNpcType() == NpcType.WILD && head.equals(other.getClaimedBedPos())).isEmpty())
            return -1;

        if (!level.hasChunkAt(head)) {
            // A saved HOME contains only the head. At the boundary we need the actual facing
            // before we can prove the second half is inside. Recheck when its chunk loads.
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos side = head.relative(dir);
                if (!area.contains(side.getX(), side.getZ())) return -1;
            }
            return home ? 1 : -1;
        }
        var state = level.getBlockState(head);
        if (!(state.getBlock() instanceof BedBlock) || state.getValue(BedBlock.PART) != BedPart.HEAD
                || state.getValue(BedBlock.OCCUPIED)) return -1;
        BlockPos foot = head.relative(state.getValue(BedBlock.FACING).getOpposite());
        if (!area.contains(foot.getX(), foot.getZ())) return -1;
        if (!level.hasChunkAt(foot)) return 1;
        if (!head.equals(NpcRoutineData.bedHead(level, head))
                || level.getBlockState(foot).getValue(BedBlock.OCCUPIED)) return -1;

        // A player spawn or an old building marker alone is not an NPC assignment.
        for (var player : level.getServer().getPlayerList().getPlayers()) {
            BlockPos spawn = player.getRespawnPosition();
            if (level.dimension().equals(player.getRespawnDimension())
                    && (head.equals(spawn) || foot.equals(spawn))) return 2;
        }
        var building = BuildingSavedData.get(level).getBuildingAt(level.dimension(), head);
        if (building != null && building.points().stream().anyMatch(p -> p.type() == BuildingPointType.BED
                && (head.equals(p.pos()) || foot.equals(p.pos())))) return 2;
        return 0;
    }
}
