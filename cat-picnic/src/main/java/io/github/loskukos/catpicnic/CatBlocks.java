package io.github.loskukos.catpicnic;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Cat bed, food bowl, cardboard box, scratching post and cat tree. */
public final class CatBlocks {
    private CatBlocks() {}

    public static class Bed extends Block {
        private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 4, 15);
        private static final VoxelShape FLOOR = Block.box(1, 0, 1, 15, 2, 15);

        public Bed(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return FLOOR;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide()) CatEvents.assignBed(level, pos, player);
            return InteractionResult.SUCCESS;
        }
    }

    public static class Bowl extends Block {
        public static final BooleanProperty FULL = BooleanProperty.create("full");
        private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 4, 12);

        public Bowl(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(FULL, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FULL);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(ItemTags.CAT_FOOD) || state.getValue(FULL)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (!level.isClientSide()) {
                level.setBlockAndUpdate(pos, state.setValue(FULL, true));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static class Box extends Block {
        private static final VoxelShape FLOOR = Block.box(1, 0, 1, 15, 1, 15);
        private static final VoxelShape SHAPE = Shapes.or(FLOOR,
                Block.box(1, 0, 1, 15, 8, 2), Block.box(1, 0, 14, 15, 8, 15),
                Block.box(1, 0, 1, 2, 8, 15), Block.box(14, 0, 1, 15, 8, 15));

        public Box(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return FLOOR;
        }
    }

    public static class ScratchingPost extends Block {
        private static final VoxelShape SHAPE = Shapes.or(Block.box(3, 0, 3, 13, 2, 13), Block.box(6, 2, 6, 10, 16, 10));

        public ScratchingPost(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    public static class CatTree extends Block {
        private static final VoxelShape SHAPE = Shapes.or(Block.box(2, 0, 2, 14, 2, 14), Block.box(6, 2, 6, 10, 14, 10),
                Block.box(1, 14, 1, 15, 16, 15));

        public CatTree(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }
}
