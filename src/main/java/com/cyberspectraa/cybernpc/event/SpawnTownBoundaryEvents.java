package com.cyberspectraa.cybernpc.event;

import com.cyberspectraa.cybernpc.config.CyberLifeConfig;

import com.cyberspectraa.cybernpc.CyberNpc;
import com.cyberspectraa.cybernpc.town.TownWildSpawnProtection;
import com.cyberspectraa.cybernpc.town.TownWildSpawnProtection.Zone;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.List;

/**
 * A faint, non-colliding particle curtain on the actual spawn-town edge.
 * Only the nearby viewer receives particles; no blocks, entities, chunk loads,
 * client-side state or additional network protocol are needed.
 */
@Mod.EventBusSubscriber(modid = CyberNpc.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpawnTownBoundaryEvents {
    private static final int RANGE = 24;
    private static final int STEP = 2;
    private static final int INTERVAL = 10;
    private static final int MAX_COLUMNS = 22;
    private static final DustParticleOptions EDGE =
            new DustParticleOptions(new Vector3f(0.35F, 0.78F, 0.93F), 0.85F);

    private SpawnTownBoundaryEvents() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (!CyberLifeConfig.TOWN_EDGE.get() || event.phase != TickEvent.Phase.END
                || !(event.level instanceof ServerLevel level)
                || (level.dimension() != Level.OVERWORLD && level.dimension() != Level.NETHER)
                || level.getGameTime() % INTERVAL != 0 || level.players().isEmpty()) return;
        List<Zone> zones = TownWildSpawnProtection.spawnTownZones(level);
        if (zones.isEmpty()) return;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || !player.hasPermissions(2)
                    || !(player.getMainHandItem().is(com.cyberspectraa.cybernpc.registry.ModItems.TOWN_REGISTER.get())
                         || player.getOffhandItem().is(com.cyberspectraa.cybernpc.registry.ModItems.TOWN_REGISTER.get()))) continue;
            double px = player.getX(), pz = player.getZ();
            // Union signed distance: omit seams where spawn, arrival and town overlap.
            if (Math.abs(distance(zones, px, pz)) > RANGE + 3) continue;
            int baseX = Math.floorDiv(player.getBlockX(), STEP) * STEP;
            int baseZ = Math.floorDiv(player.getBlockZ(), STEP) * STEP;
            int columns = 0;
            // Sample the zero contour locally. Project each lattice point to the
            // exact edge with the signed-distance gradient; no terrain scans.
            for (int x = baseX - RANGE; x <= baseX + RANGE && columns < MAX_COLUMNS; x += STEP) {
                for (int z = baseZ - RANGE; z <= baseZ + RANGE && columns < MAX_COLUMNS; z += STEP) {
                    if (Math.hypot(x - px, z - pz) > RANGE) continue;
                    double d = distance(zones, x, z);
                    if (Math.abs(d) > 1.1) continue;
                    double gx = distance(zones, x + 0.25, z) - distance(zones, x - 0.25, z);
                    double gz = distance(zones, x, z + 0.25) - distance(zones, x, z - 0.25);
                    double length = Math.hypot(gx, gz);
                    if (length < 0.0001) continue;
                    double edgeX = x - d * gx / length;
                    double edgeZ = z - d * gz / length;
                    // Coordinate system matches the block-based spawn check.
                    if (Math.abs(distance(zones, edgeX, edgeZ)) > 0.25) continue;
                    // One packet per column, with a vertical particle spread.
                    level.sendParticles(player, EDGE, false, edgeX + 0.5,
                            player.getY() + 2.0, edgeZ + 0.5,
                            9, 0.025, 1.8, 0.025, 0.0);
                    columns++;
                }
            }
        }
    }

    private static double distance(List<Zone> zones, double x, double z) {
        double result = Double.POSITIVE_INFINITY;
        for (Zone zone : zones) result = Math.min(result, zone.signedDistance(x, z));
        return result;
    }
}
