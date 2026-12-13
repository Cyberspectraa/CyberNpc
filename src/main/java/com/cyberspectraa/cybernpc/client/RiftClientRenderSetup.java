package com.cyberspectraa.cybernpc.client;

import com.cyberspectraa.cybernpc.CyberNpc;
import com.cyberspectraa.cybernpc.registry.ModBlockEntities;
import com.cyberspectraa.cybernpc.client.render.IslandRiftRenderer;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Register the animated Rift block entity renderer on the client only.
 */
@Mod.EventBusSubscriber(modid = CyberNpc.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RiftClientRenderSetup {
    private RiftClientRenderSetup() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.ISLAND_RIFT.get(), IslandRiftRenderer::new);
    }
}
