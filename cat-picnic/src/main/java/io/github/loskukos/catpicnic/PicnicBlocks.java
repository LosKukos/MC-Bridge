package io.github.loskukos.catpicnic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Blanket, basket and lantern. */
public final class PicnicBlocks {
    private PicnicBlocks() {}

    public static class Blanket extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

        public Blanket(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        /** A basket used on a blanket stands on it, instead of floating a block above the floor. */
        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(CatPicnic.BASKET.asItem())) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (!level.isClientSide()) {
                level.setBlockAndUpdate(pos, CatPicnic.BASKET_ON_BLANKET.get().defaultBlockState());
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player.isShiftKeyDown() || player.isPassenger()) return InteractionResult.PASS;
            if (level instanceof ServerLevel server && !SeatEntity.sit(server, pos, player)) return InteractionResult.PASS;
            return InteractionResult.SUCCESS;
        }
    }

    public static class Basket extends Block implements EntityBlock {
        private static final VoxelShape SHAPE = Block.box(2, 0, 3, 14, 9, 13);

        public Basket(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new BasketEntity(pos, state);
        }

        /** Right click opens the basket, sneaking with an empty hand eats straight from it. */
        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof BasketEntity basket) {
                if (!player.isShiftKeyDown()) {
                    player.openMenu(basket);
                } else {
                    for (int i = 0; i < basket.getContainerSize(); i++) {
                        ItemStack stack = basket.getItem(i);
                        FoodProperties food = stack.get(DataComponents.FOOD);
                        if (food != null && player.canEat(food.canAlwaysEat()) && player instanceof ServerPlayer eater) {
                            eat(eater, basket, i);
                            break;
                        }
                    }
                }
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** A basket standing on a blanket: its own block, so that breaking it gives both back. */
    public static class BasketOnBlanket extends Basket {
        private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 1, 16), Block.box(2, 1, 3, 14, 10, 13));

        public BasketOnBlanket(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    /** Takes one piece out of the basket and feeds it to the player, with all the effects the food has. */
    private static void eat(ServerPlayer player, BasketEntity basket, int slot) {
        ServerLevel level = player.level();
        ItemStack food = basket.getItem(slot).split(1);
        ItemStack kind = food.copy();
        crumbs(level, player, basket.getBlockPos(), kind);
        ItemStack rest = food.finishUsingItem(level, player);
        // bowls and bottles go back into the basket
        if (!rest.isEmpty() && !ItemStack.isSameItem(rest, kind)) giveBack(player, basket, rest);
        basket.setChanged();
    }

    private static void crumbs(ServerLevel level, ServerPlayer player, BlockPos basket, ItemStack food) {
        ItemParticleOption crumb = new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(food));
        Vec3 look = player.getLookAngle();
        level.sendParticles(crumb, player.getX() + look.x * 0.35, player.getEyeY() - 0.25, player.getZ() + look.z * 0.35,
                12, 0.08, 0.06, 0.08, 0.04);
        level.sendParticles(crumb, basket.getX() + 0.5, basket.getY() + 0.7, basket.getZ() + 0.5, 6, 0.15, 0.05, 0.15, 0.03);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void giveBack(ServerPlayer player, BasketEntity basket, ItemStack rest) {
        for (int i = 0; i < basket.getContainerSize(); i++) {
            if (basket.getItem(i).isEmpty()) {
                basket.setItem(i, rest);
                return;
            }
        }
        if (!player.getInventory().add(rest)) player.spawnAtLocation(player.level(), rest);
    }

    /** A hungry player sitting at the picnic takes a bite from a basket within reach. */
    static void picnicMeal(ServerPlayer player, BlockPos seat) {
        if (!player.getFoodData().needsFood()) return;
        for (BlockPos pos : BlockPos.betweenClosed(seat.offset(-2, -1, -2), seat.offset(2, 1, 2))) {
            if (!(player.level().getBlockEntity(pos) instanceof BasketEntity basket)) continue;
            for (int i = 0; i < basket.getContainerSize(); i++) {
                ItemStack stack = basket.getItem(i);
                // chorus fruit would teleport you off the blanket
                if (stack.get(DataComponents.FOOD) != null && !stack.is(Items.CHORUS_FRUIT)) {
                    eat(player, basket, i);
                    return;
                }
            }
        }
    }

    public static class BasketEntity extends BaseContainerBlockEntity {
        private NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);

        public BasketEntity(BlockPos pos, BlockState state) {
            super(CatPicnic.BASKET_ENTITY.get(), pos, state);
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.catpicnic.picnic_basket");
        }

        @Override
        protected NonNullList<ItemStack> getItems() {
            return this.items;
        }

        @Override
        protected void setItems(NonNullList<ItemStack> items) {
            this.items = items;
        }

        @Override
        public int getContainerSize() {
            return 9;
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
            return new ChestMenu(net.minecraft.world.inventory.MenuType.GENERIC_9x1, id, inventory, this, 1);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            this.items = NonNullList.withSize(9, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(input, this.items);
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            ContainerHelper.saveAllItems(output, this.items);
        }
    }

    /** Lights up on its own when it gets dark and brings fireflies. */
    public static class Lantern extends Block {
        public static final BooleanProperty LIT = BlockStateProperties.LIT;
        private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 10, 11);

        public Lantern(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
            if (!level.isClientSide()) level.scheduleTick(pos, this, 5);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            boolean dark = level.isDarkOutside();
            if (dark != state.getValue(LIT)) level.setBlockAndUpdate(pos, state.setValue(LIT, dark));
            level.scheduleTick(pos, this, 100);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(LIT) && random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.FIREFLY, pos.getX() + random.nextDouble() * 6 - 2.5,
                        pos.getY() + random.nextDouble() * 2, pos.getZ() + random.nextDouble() * 6 - 2.5, 0, 0, 0);
            }
        }
    }
}
