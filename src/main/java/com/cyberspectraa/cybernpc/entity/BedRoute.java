package com.cyberspectraa.cybernpc.entity;

import com.cyberspectraa.cybernpc.ward.WardBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.pathfinder.Path;

import java.util.LinkedHashSet;
import java.util.Set;

/** Cross-floor navigation. Never treat an endpoint below the room as arrival. */
final class BedRoute {
    private static final int SEARCH_RADIUS = 14;
    private static final int VERTICAL_STEPS = 5;

    private BedRoute() {}

    static boolean differentFloor(CyberNpcEntity npc, BlockPos bed) {
        return Math.abs(bed.getY() - npc.getBlockY()) >= 2;
    }

    static boolean start(CyberNpcEntity npc, ServerLevel level, Set<BlockPos> bedside,
                         BlockPos bed, boolean stalled) {
        var nav = npc.getNavigation();
        // A stairwell can require a much longer route than the straight-line distance.
        nav.setMaxVisitedNodesMultiplier(2.0F);
        try {
            if (!stalled && complete(npc, bedside)) return true;
            if (stairs(npc, level, bed)) return true;
            return stalled && complete(npc, bedside);
        } finally {
            nav.resetMaxVisitedNodesMultiplier();
        }
    }

    private static boolean complete(CyberNpcEntity npc, Set<BlockPos> options) {
        if (options.isEmpty()) return false;
        var nav = npc.getNavigation();
        Path path = nav.createPath(options, 0);
        return path != null && path.canReach() && !path.isDone() && nav.moveTo(path, 0.85);
    }

    // Only run after a failed room path or a stall. Check a few vertical steps at a
    // time, including stairs leading away from the bed and stairs around a corner.
    private static boolean stairs(CyberNpcEntity npc, ServerLevel level, BlockPos bed) {
        BlockPos from = npc.blockPosition();
        WardBounds area = TownWalk.area(npc);
        int direction = Integer.signum(bed.getY() - from.getY());
        int rise = Math.min(VERTICAL_STEPS, Math.abs(bed.getY() - from.getY()));
        Set<BlockPos> steps = new LinkedHashSet<>();
        Set<BlockPos> approaches = new LinkedHashSet<>();
        for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; ++dx) {
            for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; ++dz) {
                if (dx * dx + dz * dz > SEARCH_RADIUS * SEARCH_RADIUS) continue;
                BlockPos column = from.offset(dx, 0, dz);
                if (area != null && !area.contains(column.getX(), column.getZ())) continue;
                if (!level.hasChunkAt(column)) continue;
                for (int i = 0; i < rise; ++i) {
                    BlockPos stair = column.offset(0, direction > 0 ? i : -1 - i, 0);
                    var state = level.getBlockState(stair);
                    if (!(state.getBlock() instanceof StairBlock)
                            || state.getValue(StairBlock.HALF) != Half.BOTTOM) continue;
                    var uphill = state.getValue(StairBlock.FACING);
                    BlockPos low = stair.relative(uphill.getOpposite());
                    BlockPos high = stair.above();
                    BlockPos next = direction > 0 ? high : low;
                    BlockPos entry = direction > 0 ? low : high.relative(uphill);
                    if (next.getY() != from.getY() && (next.getX() != from.getX() || next.getZ() != from.getZ())
                            && TownWalk.allows(npc, next) && TownWalk.floor(level, next)) steps.add(next);
                    if (i == 0 && entry.distSqr(from) > 1 && TownWalk.allows(npc, entry)
                            && TownWalk.floor(level, entry)) approaches.add(entry);
                }
            }
        }
        return complete(npc, steps) || complete(npc, approaches);
    }
}
