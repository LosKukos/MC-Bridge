package io.github.loskukos.catpicnic;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class CatEvents {
    private CatEvents() {}

    private static final SoundEvent PURR = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("entity.cat.purr"));

    static void hearts(Cat cat, int count) {
        if (cat.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HEART, cat.getX(), cat.getY() + 0.7, cat.getZ(), count, 0.25, 0.2, 0.25, 0.0);
        }
    }

    static void purr(Cat cat) {
        cat.level().playSound(null, cat.blockPosition(), PURR, SoundSource.NEUTRAL, 1.0F, 1.0F);
    }

    @SubscribeEvent
    static void join(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Cat cat) CatGoals.addTo(cat);
    }

    @SubscribeEvent
    static void leave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof Cat cat) CatCalls.remember(cat);
    }

    @SubscribeEvent
    static void catTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Cat cat && cat.tickCount % 100 == 1) CatCalls.remember(cat);
    }

    @SubscribeEvent
    static void serverTick(ServerTickEvent.Post event) {
        CatCalls.tick(event.getServer());
    }

    /** Two players sitting on blankets next to each other get regeneration and resistance, and eat from the basket. */
    @SubscribeEvent
    static void playerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0
                || !(player.getVehicle() instanceof SeatEntity seat)) return;
        ServerLevel level = player.level();
        List<SeatEntity> others = level.getEntitiesOfClass(SeatEntity.class, seat.getBoundingBox().inflate(3.0, 1.0, 3.0),
                s -> s != seat && s.getFirstPassenger() instanceof Player);
        if (others.isEmpty()) {
            seat.together = 0;
            return;
        }
        if (++seat.together < 3) return;
        for (var effect : List.of(MobEffects.REGENERATION, MobEffects.RESISTANCE)) {
            MobEffectInstance current = player.getEffect(effect);
            // refreshing every second would keep resetting the regeneration timer
            if (current == null || current.getDuration() < 900) player.addEffect(new MobEffectInstance(effect, 1200, 0, true, true));
        }
        if (seat.together % 3 == 0) {
            level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.8, player.getZ(), 1, 0.3, 0.2, 0.3, 0.0);
        }
        if (level.isDarkOutside()) {
            level.sendParticles(ParticleTypes.FIREFLY, seat.getX(), seat.getY() + 1.2, seat.getZ(), 3, 2.0, 0.6, 2.0, 0.0);
        }
        // the first bite after a few seconds, then one every 15 seconds
        if (seat.together % 15 == 5) PicnicBlocks.picnicMeal(player, seat.blockPosition());
    }

    /** A cat with a bed does not die, it wakes up in its bed instead. */
    @SubscribeEvent(priority = EventPriority.LOW)
    static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Cat cat) || !(cat.level() instanceof ServerLevel level)) return;
        Optional<GlobalPos> bed = cat.getData(CatData.MEMORY).bed();
        ServerLevel bedLevel = bed.map(b -> level.getServer().getLevel(b.dimension())).orElse(null);
        if (!cat.isTame() || bedLevel == null || !bedLevel.getBlockState(bed.get().pos()).is(CatPicnic.BED.get())) {
            CatRegistry.get(level.getServer()).remove(cat.getUUID());
            return;
        }
        event.setCanceled(true);
        BlockPos pos = bed.get().pos();
        cat.setHealth(cat.getMaxHealth());
        cat.removeAllEffects();
        cat.clearFire();
        cat.stopRiding();
        cat.dropLeash();
        cat.setDeltaMovement(0, 0, 0);
        cat.fallDistance = 0;
        cat.getNavigation().stop();
        cat.setOrderedToSit(true);
        cat.setInSittingPose(true);
        cat.teleportTo(bedLevel, pos.getX() + 0.5, pos.getY() + 0.15, pos.getZ() + 0.5, Set.of(), cat.getYRot(), 0, false);
        bedLevel.sendParticles(ParticleTypes.HEART, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.0);
        if (cat.getOwnerReference() != null
                && level.getServer().getPlayerList().getPlayer(cat.getOwnerReference().getUUID()) instanceof ServerPlayer owner) {
            owner.sendSystemMessage(Component.translatable("message.catpicnic.respawned", cat.getName()));
        }
        CatCalls.remember(cat);
    }

    static void assignBed(Level level, BlockPos pos, Player player) {
        Optional<Cat> nearest = level.getEntitiesOfClass(Cat.class, new AABB(pos).inflate(8.0), c -> c.isTame() && c.isOwnedBy(player))
                .stream().min(Comparator.comparingDouble(c -> c.distanceToSqr(Vec3.atCenterOf(pos))));
        if (nearest.isEmpty()) {
            ((ServerPlayer) player).sendOverlayMessage(Component.translatable("message.catpicnic.bed_no_cat"));
            return;
        }
        Cat cat = nearest.get();
        GlobalPos here = GlobalPos.of(level.dimension(), pos.immutable());
        // one cat per bed
        for (Cat other : level.getEntitiesOfClass(Cat.class, new AABB(pos).inflate(32.0))) {
            if (other != cat && other.getData(CatData.MEMORY).bed().equals(Optional.of(here))) {
                other.setData(CatData.MEMORY, other.getData(CatData.MEMORY).withBed(Optional.empty()));
            }
        }
        cat.setData(CatData.MEMORY, cat.getData(CatData.MEMORY).withBed(Optional.of(here)));
        CatCalls.remember(cat);
        hearts(cat, 4);
        ((ServerPlayer) player).sendOverlayMessage(Component.translatable("message.catpicnic.bed_assigned", cat.getName()));
    }

    /** Petting (sneak + empty hand) and dressing up. */
    @SubscribeEvent
    static void interact(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Cat cat) || !cat.isTame() || event.getHand() != InteractionHand.MAIN_HAND) return;
        Player player = event.getEntity();
        ItemStack stack = player.getMainHandItem();
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        boolean ours = id.getNamespace().equals(CatPicnic.ID);
        boolean bow = ours && CatPicnic.BOWS.contains(id.getPath());
        boolean hat = ours && CatPicnic.HATS.contains(id.getPath());
        CatData.Accessories worn = cat.getData(CatData.ACCESSORIES);
        // PatPat uses the same gesture, its pats are picked up by PatPatMixin instead
        boolean pet = stack.isEmpty() && player.isShiftKeyDown() && !ModList.get().isLoaded("patpat");
        boolean undress = stack.is(Items.SHEARS) && !worn.equals(CatData.Accessories.NONE);
        if (!pet && !bow && !hat && !undress) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (cat.level().isClientSide()) return;
        if (pet) {
            pet(cat);
        } else if (undress) {
            drop(cat, worn.bow());
            drop(cat, worn.hat());
            cat.setData(CatData.ACCESSORIES, CatData.Accessories.NONE);
            cat.playSound(SoundEvents.SHEEP_SHEAR, 1.0F, 1.0F);
        } else {
            drop(cat, bow ? worn.bow() : worn.hat());
            cat.setData(CatData.ACCESSORIES, bow
                    ? new CatData.Accessories(id.getPath(), worn.hat())
                    : new CatData.Accessories(worn.bow(), id.getPath()));
            stack.consume(1, player);
            hearts(cat, 2);
        }
        CatCalls.remember(cat);
    }

    private static final Map<Cat, Long> LAST_PET = new WeakHashMap<>();

    /** Holding the button repeats pats, so they count once a second. */
    public static void pet(Cat cat) {
        long now = cat.level().getGameTime();
        Long last = LAST_PET.get(cat);
        if (last != null && now - last < 20) return;
        LAST_PET.put(cat, now);
        purr(cat);
        hearts(cat, 3);
        cat.setData(CatData.MEMORY, cat.getData(CatData.MEMORY).petted());
        CatCalls.remember(cat);
    }

    private static void drop(Cat cat, String item) {
        if (!item.isEmpty() && cat.level() instanceof ServerLevel level) {
            cat.spawnAtLocation(level, BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(CatPicnic.ID, item)));
        }
    }
}
