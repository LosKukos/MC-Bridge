package io.github.loskukos.catpicnic;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;

public final class PicnicItems {
    private PicnicItems() {}

    /** Calls all your cats back, wherever they are. */
    public static class Bell extends Item {
        public Bell(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0F, 1.6F);
            if (player instanceof ServerPlayer server) {
                int called = CatCalls.call(server);
                server.sendOverlayMessage(Component.translatable(called == 0 ? "message.catpicnic.no_cats" : "message.catpicnic.called", called));
                player.getCooldowns().addCooldown(player.getItemInHand(hand), 60);
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static class Yarn extends Item {
        public Yarn(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5F, 0.6F);
            if (level instanceof ServerLevel server) {
                Projectile.spawnProjectileFromRotation(YarnEntity::new, server, stack, player, 0.0F, 0.8F, 1.0F);
            }
            stack.consume(1, player);
            return InteractionResult.SUCCESS;
        }
    }

    /** A book with one page about each of your cats. */
    public static class Diary extends Item {
        public Diary(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer server) {
                ItemStack stack = player.getItemInHand(hand);
                List<Filterable<Component>> pages = new ArrayList<>();
                for (CatRegistry.Known cat : CatCalls.known(server)) {
                    CatData.Memory m = cat.memory();
                    Component page = Component.empty()
                            .append(Component.literal(cat.name() + "\n\n"))
                            .append(Component.translatable("diary.catpicnic.pets", m.pets())).append("\n")
                            .append(Component.translatable("diary.catpicnic.meals", m.meals())).append("\n")
                            .append(Component.translatable("diary.catpicnic.gifts", m.gifts())).append("\n\n")
                            .append(m.slept().isEmpty()
                                    ? Component.translatable("diary.catpicnic.never_slept")
                                    : Component.translatable("diary.catpicnic.slept", m.slept().get().pos().getX(),
                                            m.slept().get().pos().getY(), m.slept().get().pos().getZ()));
                    pages.add(Filterable.passThrough(page));
                }
                if (pages.isEmpty()) pages.add(Filterable.passThrough(Component.translatable("message.catpicnic.no_cats")));
                stack.set(DataComponents.WRITTEN_BOOK_CONTENT,
                        new WrittenBookContent(Filterable.passThrough("Cat diary"), player.getScoreboardName(), 0, pages, true));
                server.openItemGui(stack, hand);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
