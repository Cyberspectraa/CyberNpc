package com.cyberspectraa.cybernpc.entity;

import com.cyberspectraa.cybernpc.dialogue.NpcDialogueController;
import com.cyberspectraa.cybernpc.rift.RiftEscort;
import com.cyberspectraa.cybernpc.town.NpcRoutineData;
import com.cyberspectraa.cybernpc.ward.WardBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** One movement owner for a resident's return, daily routine or free time. */
final class NpcRoutineGoal extends Goal {
    private final CyberNpcEntity npc;
    @Nullable private BlockPos target;
    @Nullable private BlockPos stand;
    @Nullable private WardBounds lastArea;
    private boolean bedtime;
    private boolean returning;
    private int retry;
    private int failedBedRoutes;
    private int sampleAt;
    @Nullable private Vec3 sample;
    @Nullable private BlockPos lastDeparture;
    private int nextBedCheck;
    @Nullable private Map<BlockPos, Integer> failedBeds;

    NpcRoutineGoal(CyberNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Nullable
    private BlockPos assignment(ServerLevel level) {
        if (!NpcRoutineData.eligible(npc)) return null;
        var routine = NpcRoutineData.get(level).routine(level, npc.getUUID());
        if (routine == null) return null;
        return level.isNight() ? routine.bed() : routine.work();
    }

    @Override
    public boolean canUse() {
        if (!(npc.level() instanceof ServerLevel level) || !npc.isAlive() || npc.getNpcType() == NpcType.WILD
                || npc.isZombifying() || RiftEscort.active(npc) || NpcDialogueController.isConversing(npc)) return false;
        WardBounds area = TownWalk.area(npc);
        if (area != null && !area.contains(npc.getX(), npc.getZ())) return true;
        if (npc.isSpecialServiceNpc()) return false;
        return area != null || assignment(level) != null;
    }

    @Override public boolean canContinueToUse() { return canUse(); }
    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void start() {
        target = null;
        stand = null;
        lastArea = null;
        returning = false;
        retry = 0;
    }

    @Override public void stop() {
        if (npc.isSleeping()) npc.stopSleeping();
        npc.getNavigation().stop();
    }

    @Override public void tick() {
        if (!(npc.level() instanceof ServerLevel level)) return;
        WardBounds area = TownWalk.area(npc);
        boolean outside = area != null && !area.contains(npc.getX(), npc.getZ());
        if (area != null && !outside && (area != lastArea || npc.tickCount >= nextBedCheck)) {
            // Use a deadline. Dialogue and other goals can occupy the exact scheduled tick.
            if (failedBeds != null) failedBeds.values().removeIf(until -> until <= npc.tickCount);
            boolean claimed = AutoBedClaim.tick(npc, level, area,
                    failedBeds == null ? Set.of() : failedBeds.keySet());
            nextBedCheck = npc.tickCount + (claimed ? 100 : 40) + Math.floorMod(npc.getId(), 10);
        }
        boolean night = level.isNight();
        BlockPos wanted = outside ? null : assignment(level);
        if (wanted != null && area != null && (!area.contains(wanted.getX(), wanted.getZ())
                || (night && level.hasChunkAt(wanted) && level.getBlockState(wanted).getBlock() instanceof BedBlock
                    && !TownWalk.bedInside(npc, wanted)))) wanted = null;
        if (area != lastArea || outside != returning || night != bedtime || !Objects.equals(wanted, target)) {
            if (npc.isSleeping() && (outside || !night || wanted == null
                    || !npc.getSleepingPos().filter(wanted::equals).isPresent())) npc.stopSleeping();
            npc.getNavigation().stop();
            failedBedRoutes = 0;
            sample = null;
            lastDeparture = null;
            lastArea = area;
            target = wanted;
            stand = null;
            retry = 0;
            bedtime = night;
            returning = outside;
        }
        if (outside) {
            if (ready()) {
                BlockPos here = npc.blockPosition();
                BlockPos entry = new BlockPos(area.returnX(here.getX()), here.getY(), area.returnZ(here.getZ()));
                retry = TownWalk.approach(npc, level, entry, 0.9) ? 5 : 30;
            }
            return;
        }
        if (target == null) {
            if (area != null && ready()) {
                TownWalk.roam(npc, level, area, false);
                retry = 40 + npc.getRandom().nextInt(81);
            }
            return;
        }

        if (level.hasChunkAt(target)) {
            if (night) {
                if (!target.equals(NpcRoutineData.bedHead(level, target))) {
                    waitForAnchor();
                    return;
                }
                if (npc.isSleeping()) return;
                if (level.getBlockState(target).getValue(BedBlock.OCCUPIED)) {
                    waitForAnchor();
                    return;
                }
            } else if (level.getBlockState(target).isAir()) {
                waitForAnchor();
                return;
            }
        }

        if (stand != null) {
            if (!TownWalk.floor(level, stand)) {
                stand = null;
                retry = 0;
            } else if (onTile(stand)) {
                if (!npc.getNavigation().isDone()) npc.getNavigation().stop();
                npc.setSprinting(false);
                return;
            } else if (npc.blockPosition().distSqr(stand) <= 24 * 24) {
                // A push should not silently turn the neighbouring tile into a new post.
                if (!ready()) return;
                if (TownWalk.start(npc, Set.of(stand), stand, 0.85)) {
                    retry = 5;
                    return;
                }
                stand = null;
            }
        }
        boolean stalled = night && stalledRoute();
        if (!ready()) return;
        boolean vertical = night && BedRoute.differentFloor(npc, target);
        if (npc.blockPosition().distSqr(target) > 24 * 24 || !level.hasChunkAt(target)) {
            boolean moving = stalled && vertical && BedRoute.start(npc, level, Set.of(), target, true);
            if (!moving) moving = TownWalk.approach(npc, level, target, 0.85);
            if (!moving && vertical && !stalled) moving = BedRoute.start(npc, level, Set.of(), target, false);
            retry = moving ? 5 : 30;
            if (night) checkBedRoute(level, moving);
            return;
        }

        // Search all legal sides together. A floor marker needs neighbouring spaces
        // one block higher, while a wall-mounted marker may need spaces lower down.
        Set<BlockPos> options = new LinkedHashSet<>();
        // Stand on a floor marker. At a raised workbench use the clear floor beside it.
        if (!night && isFloorMarker(level, target)) add(level, options, target.above());
        if (options.isEmpty()) sides(level, options, target);
        if (!night && options.isEmpty()) add(level, options, target.above());
        if (night) sides(level, options, target.relative(level.getBlockState(target)
                .getValue(BedBlock.FACING).getOpposite()));
        for (BlockPos p : options) {
            if (night ? !arrived(p) : !onTile(p)) continue;
            npc.getNavigation().stop();
            stand = p;
            if (night) {
                npc.setSprinting(false);
                npc.startSleeping(target);
                stand = null;
            }
            return;
        }
        boolean started = vertical
                ? BedRoute.start(npc, level, options, target, stalled || failedBedRoutes > 0)
                : TownWalk.start(npc, options, target, 0.85);
        retry = started ? 5 : 30;
        if (night) checkBedRoute(level, started);
    }

    private boolean stalledRoute() {
        if (sample == null || npc.getNavigation().isDone() || npc.tickCount < sampleAt) return false;
        boolean stuck = npc.distanceToSqr(sample) < 0.25;
        sample = npc.position();
        sampleAt = npc.tickCount + 60;
        if (stuck) {
            npc.getNavigation().stop();
            retry = 0;
        }
        return stuck;
    }

    private void checkBedRoute(ServerLevel level, boolean started) {
        // Starting the same path over and over without leaving the tile is also a failure.
        BlockPos here = npc.blockPosition();
        sample = started ? npc.position() : null;
        sampleAt = npc.tickCount + 60;
        if (started && !here.equals(lastDeparture)) failedBedRoutes = 0;
        else if (++failedBedRoutes >= 4) {
            // Let an inaccessible automatic choice go. A manual assignment always wins.
            var data = NpcRoutineData.get(level);
            var current = data.routine(level, npc.getUUID());
            if (lastArea != null && current != null && current.automaticBed() && target.equals(current.bed())) {
                npc.getNavigation().stop();
                if (failedBeds == null) failedBeds = new HashMap<>();
                failedBeds.put(target, npc.tickCount + 1200);
                nextBedCheck = 0;
                data.clear(level, npc.getUUID(), target, true);
            }
            failedBedRoutes = 0;
        }
        lastDeparture = here;
    }

    private boolean ready() {
        if (!npc.getNavigation().isDone()) return false;
        return --retry <= 0;
    }

    private boolean isFloorMarker(ServerLevel level, BlockPos block) {
        if (!TownWalk.floor(level, block.above())) return false;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos side = block.relative(dir);
            if (TownWalk.allows(npc, side) && TownWalk.floor(level, side)) return false;
        }
        return true;
    }

    private boolean onTile(BlockPos p) {
        BlockPos feet = npc.blockPosition();
        return feet.getX() == p.getX() && feet.getZ() == p.getZ() && arrived(p);
    }

    private boolean arrived(BlockPos p) {
        return npc.distanceToSqr(Vec3.atBottomCenterOf(p)) <= 0.85;
    }

    private void waitForAnchor() {
        if (npc.isSleeping()) npc.stopSleeping();
        npc.getNavigation().stop();
        stand = null;
        retry = 10;
    }

    private void sides(ServerLevel level, Set<BlockPos> options, BlockPos base) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos side = base.relative(dir);
            add(level, options, side);
            add(level, options, side.above());
            add(level, options, side.below());
        }
    }

    private void add(ServerLevel level, Set<BlockPos> options, BlockPos p) {
        if (TownWalk.allows(npc, p) && TownWalk.floor(level, p)
                && !(level.getBlockState(p.below()).getBlock() instanceof BedBlock)) options.add(p);
    }
}
