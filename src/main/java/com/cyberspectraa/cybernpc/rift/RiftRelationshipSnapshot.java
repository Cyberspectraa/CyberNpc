package com.cyberspectraa.cybernpc.rift;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Reads existing authoritative player saves once per departure, including offline players. */
final class RiftRelationshipSnapshot {
    private RiftRelationshipSnapshot() {}

    static ListTag capture(MinecraftServer server, String storyId) throws IOException {
        Map<UUID, CompoundTag> rows = new LinkedHashMap<>();
        java.util.Set<UUID> online = new java.util.HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID uuid = player.getUUID();
            online.add(uuid);
            add(rows, uuid, player.getGameProfile().getName(), player.getPersistentData(), storyId);
        }
        Path directory = server.getWorldPath(LevelResource.PLAYER_DATA_DIR);
        if (Files.isDirectory(directory)) {
            try (var files = Files.list(directory)) {
                for (Path path : files.filter(p -> p.getFileName().toString().endsWith(".dat")).toList()) {
                    String filename = path.getFileName().toString();
                    UUID uuid;
                    try { uuid = UUID.fromString(filename.substring(0, filename.length()-4)); }
                    catch (IllegalArgumentException ignored) { continue; }
                    if (online.contains(uuid)) continue;
                    CompoundTag saved = NbtIo.readCompressed(path.toFile());
                    CompoundTag forge = saved.getCompound("ForgeData");
                    String name = server.getProfileCache().get(uuid)
                            .map(profile -> profile.getName()).orElse(uuid.toString());
                    add(rows, uuid, name, forge, storyId);
                }
            }
        }
        ListTag result = new ListTag();
        rows.values().stream()
                .sorted(java.util.Comparator.comparing(t -> t.getString("Name"), String.CASE_INSENSITIVE_ORDER))
                .forEach(result::add);
        return result;
    }

    private static void add(Map<UUID, CompoundTag> rows, UUID uuid, String name,
                            CompoundTag root, String id) {
        CompoundTag value = root.getCompound("CyberNpcTownCharacters").getCompound(id);
        // Do not list every player merely because the dialogue preview created an empty tag.
        int visits = value.getInt("Visits");
        int trust = value.getInt("Trust"), affection = value.getInt("Affection");
        if (visits <= 0 && trust == 0 && affection == 0
                && value.getCompound("Memories").isEmpty()) return;
        CompoundTag row = new CompoundTag();
        row.putUUID("UUID", uuid);
        row.putString("Name", name);
        row.putInt("Visits", Math.max(0, visits));
        row.putInt("Trust", Math.max(-10, Math.min(10, trust)));
        row.putInt("Affection", Math.max(-10, Math.min(10, affection)));
        if (value.contains("Memories", Tag.TAG_COMPOUND))
            row.put("Memories", value.getCompound("Memories").copy());
        rows.put(uuid, row);
    }
}
