package com.cyberspectraa.cybernpc.event;

import com.cyberspectraa.cybernpc.entity.CyberNpcEntity;
import com.cyberspectraa.cybernpc.entity.TownWalk;
import com.cyberspectraa.cybernpc.CyberNpc;
import com.cyberspectraa.cybernpc.ward.SpawnWardData;
import com.cyberspectraa.cybernpc.ward.WardBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CyberNpc.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpawnWardEvents {
    private SpawnWardEvents() {}

    @SubscribeEvent
    public static void load(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) SpawnWardData.get(level);
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) SpawnWardData.unload(level);
    }

    @SubscribeEvent
    public static void chunk(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk
                && level.getServer().isSameThread()) SpawnWardData.get(level).checkChunk(chunk);
    }

    @SubscribeEvent
    public static void unloadChunk(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk
                && level.getServer().isSameThread()) {
            SpawnWardData data = SpawnWardData.existing(level);
            if (data != null) data.beds.unloaded(chunk.getPos());
        }
    }

    // Leave breeding, buckets, eggs, conversions, commands and constructed mobs alone.
    private static boolean automatic(MobSpawnType reason) {
        return reason != null && switch (reason) {
            case NATURAL, CHUNK_GENERATION, SPAWNER, STRUCTURE, PATROL, REINFORCEMENT,
                    JOCKEY, EVENT, TRIGGERED, MOB_SUMMONED -> true;
            default -> false;
        };
    }

    private static boolean deny(ServerLevel level, MobSpawnType reason, double x, double z) {
        WardBounds area = SpawnWardData.bounds(level);
        return area != null && area.contains(x, z) && automatic(reason);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void placement(MobSpawnEvent.SpawnPlacementCheck event) {
        BlockPos pos = event.getPos();
        if (deny(event.getLevel().getLevel(), event.getSpawnType(), pos.getX(), pos.getZ()))
            event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void position(MobSpawnEvent.PositionCheck event) {
        if (deny(event.getLevel().getLevel(), event.getSpawnType(), event.getX(), event.getZ()))
            event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void finalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (deny(event.getLevel().getLevel(), event.getSpawnType(), event.getX(), event.getZ())) {
            // Cancelling only the event skips initialization but would still add the mob.
            event.setSpawnCancelled(true);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void explosionStart(ExplosionEvent.Start event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        WardBounds area = SpawnWardData.bounds(level);
        Vec3 origin = event.getExplosion().getPosition();
        if (area != null && area.contains(origin.x, origin.z)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void explosionEdge(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        WardBounds area = SpawnWardData.bounds(level);
        if (area == null) return;
        event.getAffectedBlocks().removeIf(pos -> area.contains(pos.getX(), pos.getZ()));
        event.getAffectedEntities().removeIf(entity -> area.contains(entity.getX(), entity.getZ()));
    }

    static boolean hostile(Entity entity) {
        if (!(entity instanceof Mob mob)) return false;
        if (mob instanceof TamableAnimal animal && animal.isTame()) return false;
        if (mob instanceof OwnableEntity owned && owned.getOwnerUUID() != null) return false;
        return mob instanceof Enemy || mob.getType().getCategory() == MobCategory.MONSTER;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void teleport(EntityTeleportEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        WardBounds area = SpawnWardData.bounds(level);
        if (area != null && event.getEntity() instanceof CyberNpcEntity npc && TownWalk.area(npc) != null
                && area.contains(npc.getX(), npc.getZ()) && !area.contains(event.getTargetX(), event.getTargetZ())) {
            event.setCanceled(true);
            return;
        }
        if (area != null && hostile(event.getEntity())
                && area.overlaps(event.getTargetX(), event.getTargetZ(), event.getEntity().getBbWidth() * 0.5))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void target(LivingChangeTargetEvent event) {
        Entity target = event.getNewTarget();
        if (target == null || !(event.getEntity().level() instanceof ServerLevel level)) return;
        WardBounds area = SpawnWardData.bounds(level);
        if (area != null && area.contains(target.getX(), target.getZ()) && hostile(event.getEntity()))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void beforeMovement(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)) return;
        WardBounds area = SpawnWardData.bounds(level);
        if (area == null) return;
        if (mob instanceof CyberNpcEntity npc && TownWalk.area(npc) != null) {
            if (area.contains(npc.getX(), npc.getZ())) SpawnWardData.get(level).movement.watch(npc);
            return;
        }
        if (!hostile(mob)) return;
        Entity target = mob.getTarget();
        if (target != null && area.contains(target.getX(), target.getZ())) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        SpawnWardData.get(level).movement.watch(mob);
    }

    @SubscribeEvent
    public static void afterMovement(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level) {
            SpawnWardData data = SpawnWardData.get(level);
            data.movement.finish(level, SpawnWardData.bounds(level));
            data.beds.tick(level);
        }
    }
}
