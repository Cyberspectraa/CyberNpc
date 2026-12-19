package com.cyberspectraa.cybernpc.entity;

import com.cyberspectraa.cybernpc.ward.WardBounds;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** Let vanilla A* find a route around obstacles without using shortcuts outside town. */
final class TownNavigation extends GroundPathNavigation {
    private final CyberNpcEntity npc;
    private WardBounds previous;

    TownNavigation(CyberNpcEntity npc, Level level) {
        super(npc, level);
        this.npc = npc;
    }

    @Override
    protected PathFinder createPathFinder(int budget) {
        nodeEvaluator = new TownNodes();
        nodeEvaluator.setCanPassDoors(true);
        return new PathFinder(nodeEvaluator, budget);
    }

    @Override
    public void tick() {
        WardBounds area = TownWalk.area(npc);
        // Recheck an existing route once when a ward changes or a resident enters town.
        // Keep a legal path selected by a goal earlier in the same tick.
        WardBounds active = area != null && area.contains(npc.getX(), npc.getZ()) ? area : null;
        if (previous != active) {
            previous = active;
            var path = getPath();
            if (active != null && path != null) {
                for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
                    var node = path.getNode(i);
                    if (!active.contains(node.x, node.z)) {
                        stop();
                        break;
                    }
                }
            }
        }
        super.tick();
    }

    private static final class TownNodes extends WalkNodeEvaluator {
        private WardBounds limit;

        @Override
        public void prepare(PathNavigationRegion region, Mob mob) {
            super.prepare(region, mob);
            WardBounds area = mob instanceof CyberNpcEntity npc ? TownWalk.area(npc) : null;
            limit = area != null && area.contains(mob.getX(), mob.getZ()) ? area : null;
        }

        @Override
        public BlockPathTypes getBlockPathType(BlockGetter level, int x, int y, int z, Mob mob) {
            if (limit != null && !limit.contains(x, z)) return BlockPathTypes.BLOCKED;
            return super.getBlockPathType(level, x, y, z, mob);
        }

        @Override
        public void done() {
            limit = null;
            super.done();
        }
    }
}
