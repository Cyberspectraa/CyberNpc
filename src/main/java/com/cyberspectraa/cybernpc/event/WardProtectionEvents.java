package com.cyberspectraa.cybernpc.event;

import com.cyberspectraa.cybernpc.CyberNpc;
import com.cyberspectraa.cybernpc.entity.CyberNpcEntity;
import com.cyberspectraa.cybernpc.ward.SpawnWardData;
import com.cyberspectraa.cybernpc.ward.WardBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/** Server-authoritative gameplay rules. Keep normal PvP, trades, doors and admin tools intact. */
@Mod.EventBusSubscriber(modid = CyberNpc.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WardProtectionEvents {
    private static final String WARD_SHOT = "CyberNpcShotFromWard";

    private WardProtectionEvents() {}

    private static boolean inside(WardBounds area, Entity entity) {
        return area.contains(entity.getX(), entity.getZ());
    }

    private static boolean blocked(Entity victim, @Nullable Entity attacker, @Nullable Entity direct) {
        if (!(victim.level() instanceof ServerLevel level)) return false;
        WardBounds area = SpawnWardData.bounds(level);
        if (area == null) return false;
        boolean protectedSide = inside(area, victim);
        // Zombie NPCs extend Zombie and remain subject to the hostile entry rule.
        if (protectedSide && victim instanceof CyberNpcEntity) return true;
        if (attacker == null && direct instanceof Projectile shot) attacker = shot.getOwner();
        if (victim instanceof Player && protectedSide && attacker != null && SpawnWardEvents.hostile(attacker))
            return true;
        if (!(victim instanceof Mob) || (protectedSide && !SpawnWardEvents.hostile(victim))) return false;
        return (attacker instanceof Player && attacker.level() == level && inside(area, attacker))
                || (direct instanceof Projectile shot && shot.getPersistentData().getBoolean(WARD_SHOT));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attack(AttackEntityEvent event) {
        // Stop the melee action before enchantment effects or knockback.
        if (blocked(event.getTarget(), event.getEntity(), null)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void launch(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof Projectile shot)) return;
        WardBounds area = SpawnWardData.bounds(level);
        if (area != null && shot.getOwner() instanceof Player shooter && inside(area, shooter))
            shot.getPersistentData().putBoolean(WARD_SHOT, true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void impact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        Projectile shot = event.getProjectile();
        if (blocked(hit.getEntity(), shot.getOwner(), shot))
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void damage(LivingAttackEvent event) {
        var source = event.getSource();
        if (blocked(event.getEntity(), source.getEntity(), source.getDirectEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void death(LivingDeathEvent event) {
        // Some mods go straight to death. Restore health before the church queue sees a death.
        if (event.getEntity() instanceof CyberNpcEntity npc && blocked(npc, null, null)) {
            event.setCanceled(true);
            npc.setHealth(npc.getMaxHealth());
        }
    }

    private static boolean protectedBlock(Player player, BlockPos pos) {
        if (!(player.level() instanceof ServerLevel level) || player.canUseGameMasterBlocks()) return false;
        WardBounds area = SpawnWardData.bounds(level);
        return area != null && area.contains(pos.getX(), pos.getZ());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void startMining(PlayerInteractEvent.LeftClickBlock event) {
        if (protectedBlock(event.getEntity(), event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void breakBlock(BlockEvent.BreakEvent event) {
        // Check the block itself so reaching in from outside cannot bypass protection.
        if (protectedBlock(event.getPlayer(), event.getPos())) event.setCanceled(true);
    }
}
