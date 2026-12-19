package com.cyberspectraa.cybernpc.town;

import com.cyberspectraa.cybernpc.config.CyberLifeConfig;
import com.cyberspectraa.cybernpc.ward.SpawnWardData;
import com.cyberspectraa.cybernpc.ward.WardBounds;

import com.cyberspectraa.cybernpc.intro.IntroSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import java.util.ArrayList;
import java.util.List;

/** Automatic exclusions and explicit wards apply to both natural Wild NPC spawn paths. */
public final class TownWildSpawnProtection {
    public static final int TOWN_BELL_RADIUS = 320;
    public static final int REGISTERED_HOME_RADIUS = 144;
    public static final int WORLD_SPAWN_RADIUS = 192;
    public static final int INTRO_ARRIVAL_RADIUS = 192;
    public static final int TOWN_MARGIN = 64;

    /** A rounded rectangle; a circle is a rectangle with equal min/max coordinates. */
    public record Zone(int minX, int maxX, int minZ, int maxZ, int radius) {
        public double signedDistance(double x, double z) {
            double cx = ((double)minX + maxX) * 0.5;
            double cz = ((double)minZ + maxZ) * 0.5;
            double dx = Math.abs(x - cx) - ((double)maxX - minX) * 0.5;
            double dz = Math.abs(z - cz) - ((double)maxZ - minZ) * 0.5;
            return Math.hypot(Math.max(0, dx), Math.max(0, dz))
                    + Math.min(0, Math.max(dx, dz)) - radius;
        }
        public boolean contains(BlockPos pos) {
            return signedDistance(pos.getX(), pos.getZ()) <= 0;
        }
        public static Zone circle(BlockPos pos, int radius) {
            return new Zone(pos.getX(), pos.getX(), pos.getZ(), pos.getZ(), radius);
        }
    }

    public static List<Zone> spawnTownZones(ServerLevel level) {
        List<Zone> zones = new ArrayList<>(3);
        if (level.dimension() == Level.OVERWORLD)
            zones.add(Zone.circle(level.getSharedSpawnPos(), CyberLifeConfig.SPAWN_RADIUS.get()));
        IntroSettings.Point arrival = IntroSettings.get(level.getServer()).arrival();
        if (arrival != null && arrival.dimension().equals(level.dimension())) {
            Zone zone = Zone.circle(arrival.pos(), CyberLifeConfig.ARRIVAL_RADIUS.get());
            if (!zones.contains(zone)) zones.add(zone);
        }
        // Optional existing landmark; no new command or marker block is necessary.
        TownLandmarks.Place town = TownLandmarks.get(level).find("spawn_town");
        if (town != null && town.dimension().equals(level.dimension().location().toString()))
            zones.add(new Zone(town.min().getX(), town.max().getX(),
                    town.min().getZ(), town.max().getZ(), CyberLifeConfig.TOWN_MARGIN.get()));
        return zones;
    }

    public static boolean blocksNaturalWildSpawn(ServerLevel level, BlockPos pos) {
        if (!CyberLifeConfig.WILD_SPAWNS.get()) return true;
        WardBounds ward = SpawnWardData.bounds(level);
        if (ward != null && ward.contains(pos.getX(), pos.getZ())) return true;
        for (Zone zone : spawnTownZones(level)) {
            if (zone.contains(pos)) return true;
        }
        return TownHomeSavedData.get(level).blocksNaturalWildSpawn(level, pos);
    }

    public static boolean withinHorizontalRange(BlockPos a, BlockPos b, int radius) {
        long dx = (long) a.getX() - b.getX();
        long dz = (long) a.getZ() - b.getZ();
        return dx * dx + dz * dz <= (long) radius * radius;
    }
    private TownWildSpawnProtection() {}
}
