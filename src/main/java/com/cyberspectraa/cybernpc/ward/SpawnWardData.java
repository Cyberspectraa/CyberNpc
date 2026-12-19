package com.cyberspectraa.cybernpc.ward;

import com.cyberspectraa.cybernpc.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** One pair per dimension. No block entity, ticking corner or ticket for either chunk. */
public final class SpawnWardData extends SavedData {
    private static final String KEY = "cybernpc_spawn_ward";
    private static final ConcurrentMap<ServerLevel, SpawnWardData> LEVELS = new ConcurrentHashMap<>();
    private BlockPos first, second;
    public final WardMovement movement = new WardMovement();
    public final WardBeds beds = new WardBeds();
    // World-generation workers only read this snapshot. Never access SavedData storage there.
    private volatile WardBounds bounds;

    public static SpawnWardData get(ServerLevel level) {
        return LEVELS.computeIfAbsent(level, l -> l.getDataStorage().computeIfAbsent(
                SpawnWardData::load, SpawnWardData::new, KEY));
    }

    public static SpawnWardData existing(ServerLevel level) { return LEVELS.get(level); }

    public static WardBounds bounds(ServerLevel level) {
        SpawnWardData data = LEVELS.get(level);
        return data == null ? null : data.bounds;
    }

    public static void unload(ServerLevel level) {
        LEVELS.remove(level);
    }

    public static SpawnWardData load(CompoundTag tag) {
        SpawnWardData data = new SpawnWardData();
        if (tag.contains("First", Tag.TAG_LONG)) data.add(BlockPos.of(tag.getLong("First")));
        if (tag.contains("Second", Tag.TAG_LONG)) data.add(BlockPos.of(tag.getLong("Second")));
        data.setDirty(false);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (first != null) tag.putLong("First", first.asLong());
        if (second != null) tag.putLong("Second", second.asLong());
        return tag;
    }

    public BlockPos first() { return first; }
    public BlockPos second() { return second; }

    public boolean canAdd(BlockPos pos) {
        return second == null && (first == null
                || first.getX() != pos.getX() || first.getZ() != pos.getZ());
    }

    public boolean add(BlockPos pos) {
        if (pos.equals(first) || pos.equals(second)) return true;
        if (!canAdd(pos)) return false;
        if (first == null) {
            first = pos.immutable();
        } else {
            second = pos.immutable();
            bounds = WardBounds.between(first.getX(), first.getZ(), second.getX(), second.getZ());
        }
        setDirty();
        return true;
    }

    public void remove(BlockPos pos) {
        if (pos.equals(first)) first = second;
        else if (!pos.equals(second)) return;
        second = null;
        bounds = null;
        beds.reset();
        setDirty();
    }

    /** Reconcile offline edits only when the corresponding full chunk is already present. */
    public void checkChunk(LevelChunk chunk) {
        beds.loaded(chunk.getPos());
        check(chunk, second);
        check(chunk, first);
    }

    private void check(LevelChunk chunk, BlockPos pos) {
        if (pos != null && (pos.getX() >> 4) == chunk.getPos().x && (pos.getZ() >> 4) == chunk.getPos().z
                && !chunk.getBlockState(pos).is(ModBlocks.SPAWN_WARD.get())) remove(pos);
    }
}
