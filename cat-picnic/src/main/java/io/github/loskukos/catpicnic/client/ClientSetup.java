package io.github.loskukos.catpicnic.client;

import io.github.loskukos.catpicnic.CatPicnic;

import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = CatPicnic.ID, dist = Dist.CLIENT)
public final class ClientSetup {
    public ClientSetup(IEventBus bus) {
        bus.addListener(ClientSetup::renderers);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CatPicnic.SEAT.get(), NoopRenderer::new);
        event.registerEntityRenderer(CatPicnic.YARN_ENTITY.get(), ThrownItemRenderer::new);
    }
}
