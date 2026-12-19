package com.cyberspectraa.cybernpc.entity;

import com.cyberspectraa.cybernpc.service.NpcServiceRole;
import com.cyberspectraa.cybernpc.town.NpcRoutineData;
import com.cyberspectraa.cybernpc.ward.SpawnWardData;
import com.cyberspectraa.cybernpc.ward.WardBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.pathfinder.Path;

import javax.annotation.Nullable;
import java.util.LinkedHashSet;
import java.util.Set;

/** Shared walking rules for residents, posts and patrols. No saved copy of the ward. */
public final class TownWalk {
    private TownWalk() {}

    @Nullable
    public static WardBounds area(CyberNpcEntity npc) {
        if (!(npc.level() instanceof ServerLevel level)) return null;
        WardBounds area = SpawnWardData.bounds(level);
        if (area == null || npc.getNpcType() == NpcType.WILD) return null;
        return NpcServiceRole.fromRole(npc.getRole()) == NpcServiceRole.COURIER ? null : area;
    }

    public static boolean allows(CyberNpcEntity npc, BlockPos pos) {
        WardBounds area = area(npc);
        return area == null || area.contains(pos.getX(), pos.getZ());
    }

    /** Daytime assignments outrank idle strolls, pursuits and following a player. */
    public static boolean onDuty(CyberNpcEntity npc) {
        if (!(npc.level() instanceof ServerLevel level) || level.isNight() || !NpcRoutineData.eligible(npc))
            return false;
        var routine = NpcRoutineData.get(level).routine(level, npc.getUUID());
        return routine != null && routine.work() != null && allows(npc, routine.work());
    }

    public static boolean bedInside(CyberNpcEntity npc, BlockPos head) {
        if (!allows(npc, head)) return false;
        if (!npc.level().hasChunkAt(head)) return false;
        var state = npc.level().getBlockState(head);
        return state.getBlock() instanceof BedBlock
                && allows(npc, head.relative(state.getValue(BedBlock.FACING).getOpposite()));
    }

    static boolean floor(ServerLevel level, BlockPos feet) {
        if (!level.hasChunkAt(feet) || !level.getFluidState(feet).isEmpty()
                || !level.getFluidState(feet.above()).isEmpty()) return false;
        var below = feet.below();
        var support = level.getBlockState(below).getCollisionShape(level, below);
        var space = level.getBlockState(feet).getCollisionShape(level, feet);
        // Paths, bottom slabs and carpet are common in town. Reject fences and walls.
        return !support.isEmpty() && support.max(Direction.Axis.Y) >= 0.5
                && support.max(Direction.Axis.Y) <= 1.0
                && (space.isEmpty() || space.max(Direction.Axis.Y) <= 0.25)
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
    }

    private static void addColumn(ServerLevel level, BlockPos p, Set<BlockPos> options) {
        for (int i = 0; i <= 8; ++i) {
            BlockPos q = p.offset(0, (i & 1) == 0 ? -i / 2 : (i + 1) / 2, 0);
            if (floor(level, q)) {
                options.add(q);
                return;
            }
        }
    }

    /** A single search for all candidates. A partial route is useful only if it closes the gap. */
    static boolean start(CyberNpcEntity npc, Set<BlockPos> options, @Nullable BlockPos goal, double speed) {
        if (options.isEmpty()) return false;
        var nav = npc.getNavigation();
        Path path = nav.createPath(options, 0);
        if (path == null || path.isDone()) return false;
        var end = path.getEndNode();
        if (end == null) return false;
        BlockPos last = new BlockPos(end.x, end.y, end.z);
        if (!path.canReach() && (goal == null || last.distSqr(goal) >= npc.blockPosition().distSqr(goal)))
            return false;
        return nav.moveTo(path, speed);
    }

    /** Short legs keep distant or unloaded anchors out of block lookups. */
    static boolean approach(CyberNpcEntity npc, ServerLevel level, BlockPos goal, double speed) {
        BlockPos from = npc.blockPosition();
        double dx = goal.getX() - from.getX(), dz = goal.getZ() - from.getZ();
        double distance = Math.hypot(dx, dz);
        WardBounds area = area(npc);
        boolean inside = area != null && area.contains(from.getX(), from.getZ());
        Set<BlockPos> options = new LinkedHashSet<>();
        for (int length = 20; length >= 5 && options.isEmpty(); length /= 2) {
            double scale = Math.min(1.0, length / Math.max(1.0, distance));
            int y = (int) Math.round((goal.getY() - from.getY()) * scale);
            for (int side : new int[]{0, 3, -3}) {
                double offset = side / Math.max(1.0, distance);
                BlockPos p = from.offset((int) Math.round(dx * scale - dz * offset), y,
                        (int) Math.round(dz * scale + dx * offset));
                if (area != null && (inside || scale == 1.0) && !area.contains(p.getX(), p.getZ())) continue;
                if (p.distSqr(goal) >= from.distSqr(goal)) continue;
                addColumn(level, p, options);
            }
        }
        return start(npc, options, goal, speed);
    }

    /** Pick nearby streets over several trips, even in a ward spanning hundreds of blocks. */
    static boolean roam(CyberNpcEntity npc, ServerLevel level, WardBounds area, boolean guard) {
        BlockPos from = npc.blockPosition();
        int radius = guard ? 18 : 10;
        int left = Math.max(area.west(), from.getX() - radius);
        int right = Math.min(area.east() - 1, from.getX() + radius);
        int top = Math.max(area.north(), from.getZ() - radius);
        int bottom = Math.min(area.south() - 1, from.getZ() + radius);
        if (left > right || top > bottom) return false;
        Set<BlockPos> options = new LinkedHashSet<>();
        for (int i = 0; i < 12 && options.size() < 3; ++i) {
            int x = left + npc.getRandom().nextInt(right - left + 1);
            int z = top + npc.getRandom().nextInt(bottom - top + 1);
            BlockPos p = new BlockPos(x, from.getY(), z);
            if (p.distSqr(from) >= (i < 8 ? (guard ? 36 : 9) : 1)) addColumn(level, p, options);
        }
        return start(npc, options, null, guard ? 0.82 : 0.70);
    }
}
