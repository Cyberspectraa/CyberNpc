package com.cyberspectraa.cybernpc.service;

import com.cyberspectraa.cybernpc.compat.CyberServerCompat;
import com.cyberspectraa.cybernpc.intro.IntroSettings;
import com.cyberspectraa.cybernpc.service.SpecialNpcSavedData.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;

/** Use the same saved church point and arrival FX as the introduction. */
final class ChurchArrival {
    private ChurchArrival() {}

    static Anchor resolve(MinecraftServer server) {
        var point = IntroSettings.get(server).arrival();
        if (point != null) return new Anchor(point.dimension(), point.pos(), point.yaw());
        var legacy = CyberServerCompat.resolveArrival(server);
        return new Anchor(legacy.level().dimension(), legacy.pos(), legacy.yaw());
    }

    /** The intro stores a block, so recover the actual surface of carpet and bottom slabs. */
    static double floorY(ServerLevel level, BlockPos feet) {
        var surface = level.getBlockState(feet).getCollisionShape(level, feet);
        return feet.getY() + (surface.isEmpty() ? 0.0 : surface.max(Direction.Axis.Y));
    }

    static boolean ready(@Nullable ServerLevel level, BlockPos feet) {
        if (level == null || !level.hasChunkAt(feet) || !level.isPositionEntityTicking(feet)) return false;
        double x = feet.getX() + 0.5D, y = floorY(level, feet), z = feet.getZ() + 0.5D;
        if (y > feet.getY() + 0.5D) return false;
        AABB space = new AABB(x - 0.3, y, z - 0.3, x + 0.3, y + 1.95, z + 0.3);
        return level.getWorldBorder().isWithinBounds(space) && level.noCollision(null, space)
                && !level.containsAnyLiquid(space)
                && (y > feet.getY() || !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty());
    }

    static void light(ServerLevel level, BlockPos feet) {
        double x = feet.getX() + 0.5D, y = floorY(level, feet), z = feet.getZ() + 0.5D;
        if (CyberServerCompat.startArrival(level, x, y, z)) return;
        // A brief column when CyberServer is absent. No permanent world particles.
        for (int i = 0; i < 24; i++) {
            level.sendParticles(ParticleTypes.END_ROD, x, y + i * 0.25D, z, 3, 0.12, 0.1, 0.12, 0.012);
        }
        level.playSound(null, feet, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.25F);
    }
}
