package com.cyberspectraa.cybernpc.rift;

import com.cyberspectraa.cybernpc.block.IslandRiftBlock;
import com.cyberspectraa.cybernpc.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;

/** Physical crossing is the central void, not the decorative spikes or particles. */
public final class RiftGeometry {
    public static final float WIDTH = 3.0F;
    public static final float HEIGHT = 4.0F;
    // y bottom, y top, left and right relative to the anchor centre.
    // Conservative approximation of the eight-frame sprite's dark opening.
    private static final double[][] CORE = {
        {0.65, 1.0, -0.25, 0.25},
        {1.0, 1.5, -0.45, 0.55},
        {1.5, 2.0, -0.60, 0.55},
        {2.0, 2.5, -0.35, 0.65},
        {2.5, 3.0, -0.45, 0.35},
        {3.0, 3.35, -0.35, 0.20}
    };

    private RiftGeometry() {}

    public static boolean intact(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return false;
        BlockState a = level.getBlockState(pos);
        BlockState b = level.getBlockState(pos.above());
        return a.is(ModBlocks.ISLAND_RIFT.get()) && b.is(ModBlocks.ISLAND_RIFT.get())
                && a.getValue(IslandRiftBlock.HALF) == DoubleBlockHalf.LOWER
                && b.getValue(IslandRiftBlock.HALF) == DoubleBlockHalf.UPPER
                && a.getValue(IslandRiftBlock.FACING) == b.getValue(IslandRiftBlock.FACING);
    }

    public static AABB bounds(BlockPos pos) {
        return new AABB(pos.getX()-1.25, pos.getY(), pos.getZ()-1.25,
                pos.getX()+2.25, pos.getY()+HEIGHT+0.25, pos.getZ()+2.25);
    }

    public static boolean intersects(Level level, BlockPos pos, AABB body) {
        if (!intact(level, pos)) return false;
        Direction facing = level.getBlockState(pos).getValue(IslandRiftBlock.FACING);
        double x = pos.getX()+0.5, z = pos.getZ()+0.5;
        for (double[] row : CORE) {
            double left = row[2], right = row[3];
            // Renderer rotates from north-facing local X to the facing.
            if (facing == Direction.SOUTH || facing == Direction.WEST) {
                double old = left; left = -right; right = -old;
            }
            AABB slice = facing.getAxis() == Direction.Axis.Z
                ? new AABB(x+left,pos.getY()+row[0],z-0.18,x+right,pos.getY()+row[1],z+0.18)
                : new AABB(x-0.18,pos.getY()+row[0],z+left,x+0.18,pos.getY()+row[1],z+right);
            if (slice.intersects(body)) return true;
        }
        return false;
    }
}
