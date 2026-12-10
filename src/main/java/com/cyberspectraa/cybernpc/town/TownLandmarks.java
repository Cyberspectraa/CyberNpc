package com.cyberspectraa.cybernpc.town;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Public geography only: independent of private building permissions and NPC jobs. */
public final class TownLandmarks extends SavedData {
    private static final String DATA_NAME = "cybernpc_town_landmarks";
    private static final int MAX_PLACES = 256;
    private final Map<String, Place> places = new LinkedHashMap<>();
    // Stored on the same world record; no separate town registration system.
    private final Map<String, Integer> wildSpawnBuffers = new LinkedHashMap<>();
    public static final int DEFAULT_WILD_BUFFER = 64;

    public record Place(String id, String name, String dimension, BlockPos min, BlockPos max) {
        public BlockPos nearest(BlockPos origin) {
            return new BlockPos(Math.max(min.getX(), Math.min(max.getX(), origin.getX())),
                    Math.max(min.getY(), Math.min(max.getY(), origin.getY())),
                    Math.max(min.getZ(), Math.min(max.getZ(), origin.getZ())));
        }

        public double distanceSquared(BlockPos origin) {
            return nearest(origin).distSqr(origin);
        }

        public String directions(BlockPos origin) {
            BlockPos destination = nearest(origin);
            int dx = destination.getX() - origin.getX();
            int dy = destination.getY() - origin.getY();
            int dz = destination.getZ() - origin.getZ();
            if (dx == 0 && dy == 0 && dz == 0) return "We're already at " + name + ".";
            String northSouth = dz < 0 ? "north" : dz > 0 ? "south" : "";
            String eastWest = dx < 0 ? "west" : dx > 0 ? "east" : "";
            String heading = northSouth + eastWest;
            long distance = Math.round(Math.hypot(dx, dz));
            String vertical = dy == 0 ? "" : " It's also " + Math.abs(dy)
                    + " blocks " + (dy > 0 ? "higher" : "lower") + ".";
            if (distance == 0) return name + " is directly " + (dy > 0 ? "above" : "below")
                    + " us, about " + Math.abs(dy) + " blocks away.";
            return name + " is about " + distance + " blocks " + heading + " of here." + vertical;
        }
    }

    public static TownLandmarks get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                TownLandmarks::load, TownLandmarks::new, DATA_NAME);
    }

    public static TownLandmarks load(CompoundTag tag) {
        TownLandmarks data = new TownLandmarks();
        ListTag rows = tag.getList("Places", Tag.TAG_COMPOUND);
        for (int i = 0; i < rows.size() && data.places.size() < MAX_PLACES; i++) {
            CompoundTag row = rows.getCompound(i);
            String id = row.getString("Id"), name = row.getString("Name");
            if (!validId(id) || !validName(name) || row.getString("Dimension").isBlank()
                    || !row.contains("Min", Tag.TAG_LONG) || !row.contains("Max", Tag.TAG_LONG)) continue;
            data.places.put(id, new Place(id, name, row.getString("Dimension"),
                    BlockPos.of(row.getLong("Min")), BlockPos.of(row.getLong("Max"))));
            if (row.contains("WildSpawnBuffer", Tag.TAG_INT)) {
                int buffer = row.getInt("WildSpawnBuffer");
                if (buffer >= 0 && buffer <= 512) data.wildSpawnBuffers.put(id, buffer);
            }
        }
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag) {
        ListTag rows = new ListTag();
        for (Place place : places.values()) {
            CompoundTag row = new CompoundTag();
            row.putString("Id", place.id());
            row.putString("Name", place.name());
            row.putString("Dimension", place.dimension());
            row.putLong("Min", place.min().asLong());
            row.putLong("Max", place.max().asLong());
            Integer buffer = wildSpawnBuffers.get(place.id());
            if (buffer != null) row.putInt("WildSpawnBuffer", buffer);
            rows.add(row);
        }
        tag.put("Places", rows);
        return tag;
    }

    private static boolean validId(String id) {
        return id.matches("[a-z0-9_-]{1,24}");
    }

    private static boolean validName(String name) {
        return !name.isBlank() && name.length() <= 48 && name.chars().noneMatch(Character::isISOControl);
    }

    public String add(ServerLevel level, String id, String name, BlockPos a, BlockPos b) {
        if (!validId(id)) return "Use a lowercase ID of 1-24 letters, digits, underscores or hyphens.";
        if (!validName(name)) return "Use a place name of 1-48 characters.";
        if (places.containsKey(id)) return "That ID already exists. Remove it first to replace it.";
        if (places.size() >= MAX_PLACES) return "The world has reached its 256 registered places.";
        if (Math.abs((long)a.getX() - b.getX()) > 512 || Math.abs((long)a.getZ() - b.getZ()) > 512)
            return "Each registered area must be at most 513 blocks wide and long.";
        BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()),
                Math.min(a.getZ(), b.getZ()));
        BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()),
                Math.max(a.getZ(), b.getZ()));
        places.put(id, new Place(id, name, level.dimension().location().toString(), min, max));
        setDirty();
        return null;
    }

    public boolean remove(String id) {
        if (places.remove(id) == null) return false;
        wildSpawnBuffers.remove(id);
        setDirty();
        return true;
    }

    public List<Place> all() { return List.copyOf(places.values()); }

    public boolean setWildSpawnBuffer(String id, int buffer) {
        if (!places.containsKey(id) || buffer < 0 || buffer > 512) return false;
        wildSpawnBuffers.put(id, buffer);
        setDirty();
        return true;
    }

    public boolean clearWildSpawnBuffer(String id) {
        if (wildSpawnBuffers.remove(id) == null) return false;
        setDirty();
        return true;
    }

    public Integer wildSpawnBuffer(String id) { return wildSpawnBuffers.get(id); }

    /** Horizontal distance to a rectangular footprint, including rounded corners. */
    public Place wildSpawnProtectedPlace(ServerLevel level, BlockPos pos) {
        String dimension = level.dimension().location().toString();
        for (var entry : wildSpawnBuffers.entrySet()) {
            Place p = places.get(entry.getKey());
            if (p == null || !p.dimension().equals(dimension)) continue;
            long dx = Math.max(0L, Math.max((long)p.min().getX() - pos.getX(),
                    (long)pos.getX() - p.max().getX()));
            long dz = Math.max(0L, Math.max((long)p.min().getZ() - pos.getZ(),
                    (long)pos.getZ() - p.max().getZ()));
            long r = entry.getValue();
            if (dx * dx + dz * dz <= r * r) return p;
        }
        return null;
    }

    public List<Place> nearby(ServerLevel level, BlockPos origin) {
        String dimension = level.dimension().location().toString();
        return places.values().stream().filter(p -> p.dimension().equals(dimension))
                .filter(p -> p.distanceSquared(origin) <= 512D * 512D)
                .sorted(Comparator.comparingDouble((Place p) -> p.distanceSquared(origin))
                        .thenComparing(Place::id)).toList();
    }
}
