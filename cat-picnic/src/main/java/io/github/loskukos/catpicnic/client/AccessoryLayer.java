package io.github.loskukos.catpicnic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.animal.feline.AbstractFelineModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.CatRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Draws bows and hats, which are ordinary item models, attached to the cat's head. */
class AccessoryLayer extends RenderLayer<CatRenderState, AbstractFelineModel<CatRenderState>> {
    AccessoryLayer(RenderLayerParent<CatRenderState, AbstractFelineModel<CatRenderState>> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, CatRenderState state, float yRot, float xRot) {
        ModelPart head = this.getParentModel().root().getChild("head");
        float size = state.isBaby ? 0.75F : 1.0F;
        // top of the head, and under the chin; model space has y pointing down
        draw(pose, collector, light, state, head, state.getRenderData(ClientSetup.HAT), size * 0.42F, 0.55F, -2.1F, 0.2F, 14.0F);
        draw(pose, collector, light, state, head, state.getRenderData(ClientSetup.BOW), size * 0.55F, 0.0F, 2.6F, -2.8F, 0.0F);
    }

    private static void draw(PoseStack pose, SubmitNodeCollector collector, int light, CatRenderState state, ModelPart head,
            ItemStackRenderState item, float size, float x, float y, float z, float tilt) {
        if (item == null || item.isEmpty()) return;
        pose.pushPose();
        head.translateAndRotate(pose);
        // kittens have a smaller head, so the offsets shrink with them
        float offset = state.isBaby ? 0.75F : 1.0F;
        pose.translate(x * offset / 16.0F, y * offset / 16.0F, z * offset / 16.0F);
        pose.scale(size, size, size);
        pose.rotateDegrees(Axis.ZP, 180.0F - tilt);
        item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }
}
