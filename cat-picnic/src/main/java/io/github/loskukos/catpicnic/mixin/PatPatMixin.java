package io.github.loskukos.catpicnic.mixin;

import io.github.loskukos.catpicnic.CatEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.feline.Cat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets a pat from the PatPat mod count as petting. Does nothing when PatPat is not installed. */
@Pseudo
@Mixin(targets = "net.lopymine.patpat.server.packet.PatPatServerPacketManager", remap = false)
public abstract class PatPatMixin {
    @Inject(method = "handlePacket", at = @At("HEAD"), require = 0)
    private static void catpicnic$pat(ServerPlayer sender, @Coerce Object packet, CallbackInfo info) {
        ServerLevel level = sender.level();
        try {
            Object patted = packet.getClass().getMethod("getPattedEntity", ServerLevel.class).invoke(packet, level);
            if (patted instanceof Cat cat && cat.isTame() && cat.distanceToSqr(sender) < 64) CatEvents.pet(cat);
        } catch (ReflectiveOperationException ignored) {
            // a PatPat version with different packets: patting still works, it just isn't counted
        }
    }
}
