package com.cyberspectraa.cybernpc.ward;

import com.cyberspectraa.cybernpc.entity.CyberNpcEntity;
import com.cyberspectraa.cybernpc.entity.TownWalk;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.IdentityHashMap;
import java.util.Map;

/** Server only. Remember existing positions by reference for one tick, never scan the ward volume. */
public final class WardMovement {
    private final Map<Mob, Vec3> starts = new IdentityHashMap<>();

    public void watch(Mob mob) {
        starts.putIfAbsent(mob, mob.position());
    }

    public void finish(ServerLevel level, WardBounds area) {
        if (starts.isEmpty()) return;
        try {
            if (area == null) return;
            for (Map.Entry<Mob, Vec3> entry : starts.entrySet()) {
                Mob mob = entry.getKey();
                if (mob.level() != level || !mob.isAlive()) continue;
                Vec3 from = entry.getValue();
                // Pathfinding handles normal travel. Catch pushes and knockback across the edge.
                if (mob instanceof CyberNpcEntity npc) {
                    if (area.contains(from.x, from.z) && !area.contains(mob.getX(), mob.getZ())
                            && TownWalk.area(npc) != null) move(npc, from);
                    continue;
                }
                double radius = mob.getBbWidth() * 0.5;
                if (!area.crosses(from.x, from.z, mob.getX(), mob.getZ(), radius)) continue;
                if (!area.overlaps(from.x, from.z, radius)) {
                    // A normal crossing. Use the last outside position, including its height.
                    move(mob, from);
                } else if (area.overlaps(mob.getX(), mob.getZ(), radius)
                        && (mob.tickCount <= 1 || (mob.tickCount + mob.getId()) % 20 == 0)) {
                    // A pre-existing resident or an unreported teleport. Let it leave normally
                    // when no safe outside destination is currently loaded.
                    evacuate(level, area, mob, radius);
                }
            }
        } finally {
            starts.clear();
        }
    }

    private static void move(Mob mob, Vec3 to) {
        if (mob.isPassenger()) mob.stopRiding();
        mob.getNavigation().stop();
        mob.setTarget(null);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.teleportTo(to.x, to.y, to.z);
        mob.fallDistance = 0.0F;
    }

    private static void evacuate(ServerLevel level, WardBounds area, Mob mob, double radius) {
        double x = mob.getX(), z = mob.getZ(), margin = radius + 0.125;
        Vec3 best = null;
        double distance = Double.POSITIVE_INFINITY;
        for (int side = 0; side < 4; side++) {
            double px = side == 0 ? area.west() - margin : side == 1 ? area.east() + margin : x;
            double pz = side == 2 ? area.north() - margin : side == 3 ? area.south() + margin : z;
            double d = Math.abs(px - x) + Math.abs(pz - z);
            if (d >= distance) continue;
            for (int step = 0; step <= 12; step++) {
                int y = mob.getBlockY() + ((step & 1) == 0 ? -step / 2 : (step + 1) / 2);
                AABB box = mob.getBoundingBox().move(px - x, y - mob.getY(), pz - z);
                if (!level.hasChunksAt(BlockPos.containing(box.minX - 1, y - 1, box.minZ - 1),
                        BlockPos.containing(box.maxX + 1, box.maxY + 1, box.maxZ + 1))) break;
                BlockPos feet = BlockPos.containing(px, y, pz);
                if (!level.getWorldBorder().isWithinBounds(box)
                        || !level.getBlockState(feet.below()).isSolidRender(level, feet.below())
                        || !level.noCollision(mob, box) || level.containsAnyLiquid(box)) continue;
                best = new Vec3(px, y, pz);
                distance = d;
                break;
            }
        }
        if (best != null) move(mob, best);
    }
}
