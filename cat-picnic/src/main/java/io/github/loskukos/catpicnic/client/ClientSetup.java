package io.github.loskukos.catpicnic.client;

import io.github.loskukos.catpicnic.CatData;
import io.github.loskukos.catpicnic.CatPicnic;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.CatRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.CatRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

@Mod(value = CatPicnic.ID, dist = Dist.CLIENT)
public final class ClientSetup {
    static final ContextKey<ItemStackRenderState> BOW = new ContextKey<>(Identifier.fromNamespaceAndPath(CatPicnic.ID, "bow"));
    static final ContextKey<ItemStackRenderState> HAT = new ContextKey<>(Identifier.fromNamespaceAndPath(CatPicnic.ID, "hat"));

    public ClientSetup(IEventBus bus) {
        bus.addListener(ClientSetup::renderers);
        bus.addListener(ClientSetup::layers);
        bus.addListener(ClientSetup::states);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CatPicnic.SEAT.get(), NoopRenderer::new);
        event.registerEntityRenderer(CatPicnic.YARN_ENTITY.get(), ThrownItemRenderer::new);
    }

    private static void layers(EntityRenderersEvent.AddLayers event) {
        CatRenderer renderer = event.getRenderer(EntityTypes.CAT);
        if (renderer != null) renderer.addLayer(new AccessoryLayer(renderer));
    }

    private static void states(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(CatRenderer.class, (Cat cat, CatRenderState state) -> {
            CatData.Accessories worn = cat.getData(CatData.ACCESSORIES);
            state.setRenderData(BOW, item(cat, worn.bow()));
            state.setRenderData(HAT, item(cat, worn.hat()));
        });
    }

    private static ItemStackRenderState item(Cat cat, String name) {
        if (name.isEmpty()) return null;
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(CatPicnic.ID, name)));
        ItemStackRenderState state = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver()
                .updateForTopItem(state, stack, ItemDisplayContext.NONE, cat.level(), null, cat.getId());
        return state;
    }
}
