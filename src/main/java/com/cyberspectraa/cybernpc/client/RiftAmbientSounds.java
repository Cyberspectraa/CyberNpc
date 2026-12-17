package com.cyberspectraa.cybernpc.client;

import com.cyberspectraa.cybernpc.config.CyberLifeConfig;

import com.cyberspectraa.cybernpc.CyberNpc;
import com.cyberspectraa.cybernpc.registry.ModSounds;
import com.cyberspectraa.cybernpc.rift.RiftBlockEntity;
import com.cyberspectraa.cybernpc.rift.RiftGeometry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Local positional audio. No packets, no server-side sound spam, no forced chunk loads. */
@Mod.EventBusSubscriber(modid = CyberNpc.MOD_ID, value = Dist.CLIENT)
public final class RiftAmbientSounds {
    private static final double RANGE_SQ = 24.0 * 24.0;
    private static final int MAX_LOOPS = 4;
    private static final Map<BlockPos, Loop> LOOPS = new HashMap<>();
    private static ClientLevel currentLevel;
    private static int ticks;

    private RiftAmbientSounds() {}

    public static void stopAll() {
        Minecraft client = Minecraft.getInstance();
        for (Loop loop : LOOPS.values()) client.getSoundManager().stop(loop);
        LOOPS.clear();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        if (currentLevel != level) {
            stopAll();
            currentLevel = level;
            ticks = 0;
        }
        if (level == null || client.player == null || client.screen instanceof RiftCreditsScreen
                || CyberLifeConfig.RIFT_IDLE_VOLUME.get() <= 0D
                || client.options.getSoundSourceVolume(SoundSource.BLOCKS) <= 0F
                || client.options.getSoundSourceVolume(SoundSource.MASTER) <= 0F) {
            if (!LOOPS.isEmpty()) stopAll();
            return;
        }
        if (client.isPaused() || ++ticks % 10 != 0) return;
        ArrayList<BlockPos> nearby = new ArrayList<>();
        int cx = client.player.getBlockX() >> 4;
        int cz = client.player.getBlockZ() >> 4;
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) {
                LevelChunk chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (var entry : chunk.getBlockEntities().entrySet()) {
                    BlockPos pos = entry.getKey();
                    if (entry.getValue() instanceof RiftBlockEntity && close(client, pos)
                            && RiftGeometry.intact(level, pos)) nearby.add(pos.immutable());
                }
            }
        }
        nearby.sort(Comparator.comparingDouble(pos -> distance(client, pos)));
        Set<BlockPos> wanted = new HashSet<>(nearby.subList(0, Math.min(MAX_LOOPS, nearby.size())));
        LOOPS.entrySet().removeIf(entry -> {
            if (wanted.contains(entry.getKey()) && !entry.getValue().isStopped()
                    && client.getSoundManager().isActive(entry.getValue())) return false;
            client.getSoundManager().stop(entry.getValue());
            return true;
        });
        for (BlockPos pos : wanted) {
            if (LOOPS.containsKey(pos)) continue;
            Loop loop = new Loop(level, pos);
            LOOPS.put(pos, loop);
            client.getSoundManager().play(loop);
        }
    }

    private static double distance(Minecraft client, BlockPos pos) {
        return client.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 1.8, pos.getZ() + 0.5);
    }

    private static boolean close(Minecraft client, BlockPos pos) {
        return client.player != null && distance(client, pos) < RANGE_SQ;
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private final ClientLevel level;
        private final BlockPos anchor;

        Loop(ClientLevel level, BlockPos pos) {
            super(ModSounds.RIFT_IDLE.get(), SoundSource.BLOCKS, RandomSource.create());
            this.level = level;
            this.anchor = pos;
            this.x = pos.getX() + 0.5;
            this.y = pos.getY() + 1.8;
            this.z = pos.getZ() + 0.5;
            this.looping = true;
            this.delay = 0;
            this.volume = CyberLifeConfig.RIFT_IDLE_VOLUME.get().floatValue();
            this.pitch = 1F;
            this.relative = false;
            this.attenuation = Attenuation.LINEAR;
        }

        @Override
        public void tick() {
            Minecraft client = Minecraft.getInstance();
            this.volume = CyberLifeConfig.RIFT_IDLE_VOLUME.get().floatValue();
            if (volume <= 0F || client.level != level || client.screen instanceof RiftCreditsScreen
                    || !close(client, anchor) || !RiftGeometry.intact(level, anchor)) stop();
        }
    }
}
