package com.cyberspectraa.cybernpc.client.render.layer;

import com.cyberspectraa.cybernpc.client.model.CyberNpcPlayerModel;
import com.cyberspectraa.cybernpc.entity.CyberNpcEntity;
import com.cyberspectraa.cybernpc.service.NpcServiceRole;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Hide only the guard's head armour during rendering; never alter equipment. */
public final class CyberNpcArmorLayer extends HumanoidArmorLayer<
        CyberNpcEntity, CyberNpcPlayerModel, HumanoidModel<CyberNpcEntity>> {

    // Forge's hook also supports custom modded armour models. A no-op model
    // hides their entire helmet geometry, including trims and enchant glint,
    // without mutating shared models or the entity's equipped ItemStack.
    private static final Model HIDDEN_HELMET = new Model(RenderType::entityCutoutNoCull) {
        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer vertices,
                                   int light, int overlay, float red, float green,
                                   float blue, float alpha) {
            // Intentionally emit no vertices.
        }
    };

    public CyberNpcArmorLayer(RenderLayerParent<CyberNpcEntity, CyberNpcPlayerModel> parent,
                             HumanoidModel<CyberNpcEntity> inner,
                             HumanoidModel<CyberNpcEntity> outer,
                             ModelManager models) {
        super(parent, inner, outer, models);
    }

    @Override
    protected Model getArmorModelHook(CyberNpcEntity entity, ItemStack stack,
                                     EquipmentSlot slot, HumanoidModel<CyberNpcEntity> model) {
        if (slot == EquipmentSlot.HEAD
                && NpcServiceRole.fromRole(entity.getRole()) == NpcServiceRole.GUARD) {
            return HIDDEN_HELMET;
        }
        return super.getArmorModelHook(entity, stack, slot, model);
    }
}
