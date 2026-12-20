package com.cyberspectraa.cybernpc.rift;

import com.cyberspectraa.cybernpc.config.CyberLifeConfig;

import com.cyberspectraa.cybernpc.dialogue.NpcDialogueController;
import com.cyberspectraa.cybernpc.entity.CyberNpcEntity;
import com.cyberspectraa.cybernpc.entity.TownWalk;
import com.cyberspectraa.cybernpc.CyberNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Voluntary, session-local escort. No teleport, forced chunks or general pet system. */
@Mod.EventBusSubscriber(modid = CyberNpc.MOD_ID)
public final class RiftEscort {
    private static final Map<UUID, Escort> ESCORTS = new HashMap<>();
    private static final int SIGHT = 16;
    private static final double MAX_FOLLOW_SQ = 48.0 * 48.0;
    private static final class Escort {
        final UUID leader;
        final String name;
        BlockPos target;
        boolean confirmed;
        Escort(ServerPlayer player) {
            leader = player.getUUID();
            name = player.getGameProfile().getName();
        }
    }
    private RiftEscort() {}

    public static boolean active(CyberNpcEntity npc) {
        return ESCORTS.containsKey(npc.getUUID());
    }
    public static boolean ownedBy(CyberNpcEntity npc, ServerPlayer player) {
        Escort escort = ESCORTS.get(npc.getUUID());
        return escort != null && escort.leader.equals(player.getUUID());
    }
    public static boolean friends(CyberNpcEntity npc, ServerPlayer player) {
        var saved = player.getPersistentData().getCompound("CyberNpcTownCharacters")
                .getCompound(npc.getStoryNpcId());
        return saved.getInt("Trust") >= CyberLifeConfig.ESCORT_TRUST.get()
                && saved.getInt("Affection") >= CyberLifeConfig.ESCORT_AFFECTION.get();
    }
    public static boolean canStart(CyberNpcEntity npc, ServerPlayer player) {
        return CyberLifeConfig.RIFT_ESCORTS.get() && !active(npc) && !TownWalk.onDuty(npc) && NpcRiftDeparture.eligible(npc) && friends(npc, player)
                && player.isAlive() && !player.isSpectator() && npc.level() == player.level()
                && TownWalk.allows(npc, npc.blockPosition()) && TownWalk.allows(npc, player.blockPosition());
    }
    public static boolean start(CyberNpcEntity npc, ServerPlayer player) {
        if (!canStart(npc, player) || !NpcRiftDeparture.canBegin(npc)) return false;
        NpcRiftDeparture.disarm(npc);
        ESCORTS.put(npc.getUUID(), new Escort(player));
        npc.getNavigation().stop();
        return true;
    }
    public static void stop(CyberNpcEntity npc) {
        if (ESCORTS.remove(npc.getUUID()) != null) npc.getNavigation().stop();
    }
    public static UUID leaderId(CyberNpcEntity npc) {
        Escort e = ESCORTS.get(npc.getUUID());
        return e == null ? null : e.leader;
    }
    public static String leaderName(CyberNpcEntity npc) {
        Escort e = ESCORTS.get(npc.getUUID());
        return e == null ? "" : e.name;
    }
    private static ServerPlayer leader(CyberNpcEntity npc, Escort e) {
        if (!(npc.level() instanceof ServerLevel level)) return null;
        return level.getServer().getPlayerList().getPlayer(e.leader);
    }
    /** Called by NPC tick even when a higher-priority combat goal is active. */
    public static boolean maintain(CyberNpcEntity npc) {
        Escort e = ESCORTS.get(npc.getUUID());
        if (e == null) return false;
        ServerPlayer p = leader(npc, e);
        if (!CyberLifeConfig.RIFT_ESCORTS.get() || p == null || !p.isAlive() || p.isSpectator() || p.level() != npc.level()
                || TownWalk.onDuty(npc) || !NpcRiftDeparture.eligible(npc) || !friends(npc, p)
                || !TownWalk.allows(npc, npc.blockPosition()) || !TownWalk.allows(npc, p.blockPosition())
                || (e.target != null && !TownWalk.allows(npc, e.target))
                || (!e.confirmed && npc.distanceToSqr(p) > MAX_FOLLOW_SQ)) {
            stop(npc);
            if (p != null) p.displayClientMessage(Component.literal(
                    npc.getName().getString() + " is no longer following you."), true);
            return false;
        }
        if (e.target != null && (!RiftGeometry.intact(npc.level(), e.target)
                || (!e.confirmed && !inRange(npc, e.target)))) {
            e.target = null;
            e.confirmed = false;
        }
        return true;
    }

    private static boolean inRange(CyberNpcEntity npc, BlockPos pos) {
        return npc.getEyePosition().distanceToSqr(Vec3.atBottomCenterOf(pos).add(0, 1.1, 0)) <= SIGHT * SIGHT;
    }

    private static boolean visible(CyberNpcEntity npc, BlockPos pos) {
        Vec3 center = Vec3.atBottomCenterOf(pos).add(0, 1.1, 0);
        return inRange(npc, pos) && npc.level().clip(new ClipContext(npc.getEyePosition(), center,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, npc)).getType() == HitResult.Type.MISS;
    }

    public static BlockPos farewellTarget(CyberNpcEntity npc, ServerPlayer player) {
        Escort e = ESCORTS.get(npc.getUUID());
        if (e == null || !e.leader.equals(player.getUUID()) || e.confirmed || !maintain(npc)) return null;
        if (e.target == null || !visible(npc, e.target)) return null;
        return e.target;
    }

    /** Bind consent to the same leader and intact Rift presented by the dialogue. */
    public static boolean confirm(CyberNpcEntity npc, ServerPlayer player, BlockPos offered) {
        if (offered == null || !offered.equals(farewellTarget(npc, player))) return false;
        ESCORTS.get(npc.getUUID()).confirmed = true;
        npc.getNavigation().stop();
        return true;
    }
    /** An intact Rift calls this for nearby followers; walls block discovery. */
    public static void notice(CyberNpcEntity npc, BlockPos pos) {
        Escort e = ESCORTS.get(npc.getUUID());
        if (e == null || e.target != null || !TownWalk.allows(npc, pos) || !maintain(npc)) return;
        if (!visible(npc, pos)) return;
        e.target = pos.immutable();
        npc.getNavigation().stop();
        ServerPlayer p = leader(npc, e);
        if (p != null) p.displayClientMessage(Component.literal(
                npc.getName().getString() + " sees the Rift. Right-click them to say goodbye."), true);
    }
    public static boolean crossing(CyberNpcEntity npc, BlockPos pos) {
        Escort e = ESCORTS.get(npc.getUUID());
        return e != null && maintain(npc) && e.confirmed && pos.equals(e.target);
    }

    public static final class FollowGoal extends Goal {
        private final CyberNpcEntity npc;
        private int repath;
        public FollowGoal(CyberNpcEntity npc) {
            this.npc = npc;
            setFlags(EnumSet.of(Flag.MOVE));
        }
        @Override public boolean canUse() {
            return maintain(npc) && !NpcDialogueController.isConversing(npc);
        }
        @Override public boolean canContinueToUse() { return canUse(); }
        @Override public void start() { repath = 0; }
        @Override public void stop() { npc.getNavigation().stop(); }
        @Override public void tick() {
            Escort e = ESCORTS.get(npc.getUUID());
            if (e == null) return;
            ServerPlayer p = leader(npc, e);
            if (p == null) return;
            if (--repath > 0) return;
            repath = 8;
            if (e.target != null && e.confirmed) {
                Vec3 at = Vec3.atBottomCenterOf(e.target);
                npc.getNavigation().moveTo(at.x, at.y, at.z, 1.05D);
            } else if (npc.distanceToSqr(p) > 6.25D) {
                npc.getNavigation().moveTo(p, 1.1D);
            } else npc.getNavigation().stop();
        }
    }
    @SubscribeEvent public static void onStop(ServerStoppedEvent event) { ESCORTS.clear(); }
}
