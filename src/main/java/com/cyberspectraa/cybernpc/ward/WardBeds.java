package com.cyberspectraa.cybernpc.ward;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Per-level, server-thread bed discovery. Ownership stays in NpcRoutineData.
 * Loaded chunks supply actual bed heads. Minecraft's saved HOME records also
 * let a distant room be discovered without requesting a terrain chunk.
 */
public final class WardBeds {
    private static final int LIVE_PER_TICK = 12;
    private final Set<ChunkPos> loaded = new HashSet<>();
    private final ArrayDeque<ChunkPos> refresh = new ArrayDeque<>();
    private final Map<ChunkPos, List<BlockPos>> heads = new HashMap<>();
    private WardBounds ward;
    private int column, row;
    private boolean checkedLoaded;
    private long nextRefresh, requestedUntil, lastTick = Long.MIN_VALUE;

    // Track positions even before the second corner is placed. Never retain a LevelChunk.
    public void loaded(ChunkPos pos) { loaded.add(pos); }
    public void unloaded(ChunkPos pos) { loaded.remove(pos); }

    public void reset() {
        ward = null;
        checkedLoaded = false;
        heads.clear();
        refresh.clear();
        requestedUntil = nextRefresh = 0;
        lastTick = Long.MIN_VALUE;
    }

    public boolean checkedLoadedChunks() { return checkedLoaded; }

    /** A caller-owned snapshot for filtering and ordering. */
    public List<BlockPos> candidates(ServerLevel level, WardBounds area) {
        if (ward != area) {
            reset();
            ward = area;
            column = area.west() >> 4;
            row = area.north() >> 4;
        }
        requestedUntil = level.getGameTime() + 60;
        tick(level);
        List<BlockPos> result = new ArrayList<>();
        for (var beds : heads.values()) result.addAll(beds);
        return result;
    }

    public void tick(ServerLevel level) {
        long now = level.getGameTime();
        if (ward == null || now > requestedUntil || lastTick == now) return;
        lastTick = now;
        int east = (ward.east() - 1) >> 4, south = (ward.south() - 1) >> 4;
        if (refresh.isEmpty() && now >= nextRefresh) {
            nextRefresh = now + 40;
            for (ChunkPos pos : loaded) {
                if (pos.x >= (ward.west() >> 4) && pos.x <= east
                        && pos.z >= (ward.north() >> 4) && pos.z <= south) refresh.addLast(pos);
            }
        }
        for (int i = 0; i < LIVE_PER_TICK && !refresh.isEmpty(); ++i) {
            ChunkPos pos = refresh.removeFirst();
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk != null) inspect(pos, chunk);
        }

        if (refresh.isEmpty()) checkedLoaded = true;

        // One incremental pass per ward. Limit disk-backed POI work to one chunk
        // per tick and pause when nobody needs a bed. Never allocate a ward-sized grid.
        for (int i = 0; i < LIVE_PER_TICK && row <= south; ++i) {
            ChunkPos pos = new ChunkPos(column, row);
            if (++column > east) {
                column = ward.west() >> 4;
                row++;
            }
            if (loaded.contains(pos)) continue;
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk != null) {
                loaded.add(pos);
                inspect(pos, chunk);
                continue;
            }
            List<BlockPos> saved = level.getPoiManager().getInChunk(type -> type.is(PoiTypes.HOME),
                            pos, PoiManager.Occupancy.ANY)
                    .map(poi -> poi.getPos().immutable())
                    .filter(p -> ward.contains(p.getX(), p.getZ())).toList();
            replace(pos, saved);
            break;
        }
    }

    private void inspect(ChunkPos pos, LevelChunk chunk) {
        List<BlockPos> beds = new ArrayList<>();
        // Includes pending block entities which have not been instantiated yet.
        for (BlockPos p : chunk.getBlockEntitiesPos()) {
            if (!ward.contains(p.getX(), p.getZ())) continue;
            var state = chunk.getBlockState(p);
            if (state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD)
                beds.add(p.immutable());
        }
        replace(pos, beds);
    }

    private void replace(ChunkPos pos, List<BlockPos> beds) {
        if (beds.isEmpty()) heads.remove(pos);
        else heads.put(pos, beds);
    }
}
