package com.cyberspectraa.cybernpc.rift;

import com.cyberspectraa.cybernpc.CyberNpc;
import com.cyberspectraa.cybernpc.dialogue.TownCharacterDialogue;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashMap;
import java.util.Map;

/** Reconcile the optional quest module from the saved departure ledger, never from a follow request. */
@Mod.EventBusSubscriber(modid = CyberNpc.MOD_ID)
public final class RiftQuestSync {
    private RiftQuestSync() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getServer() != null)
            sync(player, RiftDepartureData.get(player.getServer()));
    }

    static void refresh(MinecraftServer server) {
        RiftDepartureData data = RiftDepartureData.get(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) sync(player, data);
    }

    private static void sync(ServerPlayer player, RiftDepartureData data) {
        if (!ModList.get().isLoaded("cyberquest")) return;
        Map<ResourceLocation, String> departed = new LinkedHashMap<>();
        for (String id : RiftDepartureData.STORY_IDS) {
            if (!data.departed(id)) continue;
            ResourceLocation quest = TownCharacterDialogue.personalQuestId(id);
            if (quest != null) departed.put(quest, RiftDepartureData.name(id));
        }
        try {
            Class.forName("com.cyberspectraa.cyberquest.quest.QuestManager")
                    .getMethod("syncDepartures", ServerPlayer.class, Map.class)
                    .invoke(null, player, departed);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            LogUtils.getLogger().warn("Could not sync personal quests for {}. Check CyberQuest version.",
                    player.getUUID(), ex);
        }
    }
}
