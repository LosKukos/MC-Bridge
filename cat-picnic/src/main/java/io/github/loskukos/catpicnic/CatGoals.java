package io.github.loskukos.catpicnic;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CatGoals {
    private CatGoals() {}

    static void addTo(Cat cat) {
        cat.goalSelector.addGoal(3, new EatFromBowl(cat));
        cat.goalSelector.addGoal(3, new JoinPicnic(cat));
        cat.goalSelector.addGoal(4, new ChaseYarn(cat));
        cat.goalSelector.addGoal(5, new SleepInBed(cat));
        cat.goalSelector.addGoal(5, new UseFurniture(cat));
    }

    /** Walk to a block, then do something there for a while. */
    abstract static class VisitBlock extends Goal {
        protected final Cat cat;
        protected BlockPos target;
        protected int arrivedFor;
        private int walkingFor;
        private int cooldown;

        VisitBlock(Cat cat) {
            this.cat = cat;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        protected abstract Optional<BlockPos> search();

        protected abstract boolean stillValid(BlockState state);

        /** Called every tick once there; return false when finished. */
        protected abstract boolean stay(ServerLevel level);

        /** Height of the spot the cat ends up on. */
        protected double height() {
            return 0.15;
        }

        protected boolean standsOnTarget() {
            return true;
        }

        @Override
        public boolean canUse() {
            if (!this.cat.isTame() || this.cat.isOrderedToSit() || this.cat.isLeashed()) return false;
            if (this.cooldown-- > 0) return false;
            this.cooldown = this.adjustedTickDelay(40);
            Optional<BlockPos> found = this.search();
            found.ifPresent(p -> this.target = p);
            return found.isPresent();
        }

        @Override
        public boolean canContinueToUse() {
            return !this.cat.isOrderedToSit() && this.walkingFor < this.adjustedTickDelay(400)
                    && this.stillValid(this.cat.level().getBlockState(this.target));
        }

        @Override
        public void start() {
            this.arrivedFor = 0;
            this.walkingFor = 0;
            this.cat.setInSittingPose(false);
        }

        @Override
        public void tick() {
            Vec3 spot = Vec3.atBottomCenterOf(this.target).add(0, this.height(), 0);
            double flat = this.cat.position().subtract(spot).horizontalDistanceSqr();
            double reach = this.height() > 0.5 || !this.standsOnTarget() ? 2.6 : 0.8;
            if (this.arrivedFor == 0 && flat > reach) {
                this.walkingFor++;
                if (flat <= 3.0) {
                    // paths end one block short of their target, the last step is walked directly
                    this.cat.getNavigation().stop();
                    this.cat.getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 1.0);
                } else if (this.walkingFor % 5 == 1) {
                    this.cat.getNavigation().moveTo(spot.x, this.target.getY(), spot.z, 1.0);
                }
                return;
            }
            if (this.arrivedFor == 0) {
                this.cat.getNavigation().stop();
                if (this.standsOnTarget()) this.cat.setPos(spot.x, spot.y, spot.z);
            }
            this.arrivedFor++;
            if (!this.stay((ServerLevel) this.cat.level())) this.walkingFor = Integer.MAX_VALUE;
        }

        @Override
        public void stop() {
            this.cat.setLying(false);
            this.cat.setInSittingPose(false);
            this.cat.getNavigation().stop();
            this.cooldown = this.adjustedTickDelay(200);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        protected Optional<BlockPos> nearest(BlockPos center, int radius, Predicate<BlockState> test) {
            return this.nearest(center, radius, test, p -> true);
        }

        protected Optional<BlockPos> nearest(BlockPos center, int radius, Predicate<BlockState> test, Predicate<BlockPos> free) {
            BlockPos best = null;
            for (BlockPos p : BlockPos.betweenClosed(center.offset(-radius, -3, -radius), center.offset(radius, 3, radius))) {
                if ((best == null || p.distSqr(center) < best.distSqr(center)) && test.test(this.cat.level().getBlockState(p)) && free.test(p)
                        && this.cat.level().getEntitiesOfClass(Cat.class, new AABB(p), c -> c != this.cat).isEmpty()) {
                    best = p.immutable();
                }
            }
            return Optional.ofNullable(best);
        }
    }

    static class EatFromBowl extends VisitBlock {
        EatFromBowl(Cat cat) {
            super(cat);
        }

        private boolean hungry() {
            return this.cat.getHealth() < this.cat.getMaxHealth()
                    || this.cat.level().getGameTime() - this.cat.getData(CatData.MEMORY).fedAt() > 6000;
        }

        private static boolean full(BlockState s) {
            return s.is(CatPicnic.BOWL.get()) && s.getValue(CatBlocks.Bowl.FULL);
        }

        @Override
        protected Optional<BlockPos> search() {
            return this.hungry() ? this.nearest(this.cat.blockPosition(), 12, EatFromBowl::full) : Optional.empty();
        }

        @Override
        protected boolean stillValid(BlockState state) {
            return full(state);
        }

        @Override
        protected boolean standsOnTarget() {
            return false;
        }

        @Override
        protected boolean stay(ServerLevel level) {
            this.cat.getLookControl().setLookAt(Vec3.atCenterOf(this.target));
            if (this.arrivedFor < this.adjustedTickDelay(30)) return true;
            level.setBlockAndUpdate(this.target, level.getBlockState(this.target).setValue(CatBlocks.Bowl.FULL, false));
            this.cat.heal(this.cat.getMaxHealth());
            this.cat.playSound(SoundEvents.GENERIC_EAT.value(), 1.0F, 1.4F);
            this.cat.setData(CatData.MEMORY, this.cat.getData(CatData.MEMORY).fed(level.getGameTime()));
            CatEvents.hearts(this.cat, 4);
            return false;
        }
    }

    /** The cat curls up on the blanket next to its sitting owner, and sometimes brings a flower. */
    static class JoinPicnic extends VisitBlock {
        JoinPicnic(Cat cat) {
            super(cat);
        }

        private Player sittingOwner() {
            return this.cat.getOwner() instanceof Player p && p.getVehicle() instanceof SeatEntity
                    && p.level() == this.cat.level() && this.cat.distanceToSqr(p) < 400 ? p : null;
        }

        @Override
        protected Optional<BlockPos> search() {
            Player owner = this.sittingOwner();
            if (owner == null) return Optional.empty();
            // the closest blanket is usually the one the owner sits on, so occupied ones are skipped while searching
            return this.nearest(owner.blockPosition().above(), 3, s -> s.is(CatPicnic.BLANKET.get()),
                    p -> this.cat.level().getEntitiesOfClass(SeatEntity.class, new AABB(p)).isEmpty());
        }

        @Override
        protected boolean stillValid(BlockState state) {
            return state.is(CatPicnic.BLANKET.get()) && this.sittingOwner() != null;
        }

        @Override
        protected double height() {
            return 0.07;
        }

        @Override
        protected boolean stay(ServerLevel level) {
            this.cat.setLying(true);
            CatData.Memory memory = this.cat.getData(CatData.MEMORY);
            if (this.arrivedFor > this.adjustedTickDelay(600) && level.getGameTime() - memory.giftAt() > 24000
                    && this.cat.getOwner() instanceof ServerPlayer owner) {
                ItemStack flower = new ItemStack(List.of(Items.POPPY, Items.DANDELION, Items.CORNFLOWER, Items.OXEYE_DAISY,
                        Items.PINK_TULIP, Items.ALLIUM).get(this.cat.getRandom().nextInt(6)));
                level.addFreshEntity(new ItemEntity(level, owner.getX(), owner.getY() + 0.5, owner.getZ(), flower));
                owner.sendOverlayMessage(Component.translatable("message.catpicnic.gift", this.cat.getName()));
                this.cat.setData(CatData.MEMORY, memory.gifted(level.getGameTime()));
                CatEvents.hearts(this.cat, 6);
            }
            return true;
        }
    }

    static class SleepInBed extends VisitBlock {
        SleepInBed(Cat cat) {
            super(cat);
        }

        @Override
        protected Optional<BlockPos> search() {
            Optional<GlobalPos> bed = this.cat.getData(CatData.MEMORY).bed();
            if (bed.isEmpty() || bed.get().dimension() != this.cat.level().dimension()) return Optional.empty();
            boolean tired = this.cat.level().isDarkOutside() || this.cat.getRandom().nextInt(30) == 0;
            BlockPos pos = bed.get().pos();
            return tired && this.cat.blockPosition().closerThan(pos, 24)
                    && this.cat.level().getBlockState(pos).is(CatPicnic.BED.get()) ? Optional.of(pos) : Optional.empty();
        }

        @Override
        protected boolean stillValid(BlockState state) {
            return state.is(CatPicnic.BED.get());
        }

        @Override
        protected boolean stay(ServerLevel level) {
            this.cat.setLying(true);
            if (this.arrivedFor == 1) {
                this.cat.setData(CatData.MEMORY,
                        this.cat.getData(CatData.MEMORY).withSlept(GlobalPos.of(level.dimension(), this.target)));
            }
            // naps end after a while by day, at night the cat stays
            return level.isDarkOutside() || this.arrivedFor < this.adjustedTickDelay(600);
        }
    }

    /** Box, cat tree and scratching post. */
    static class UseFurniture extends VisitBlock {
        UseFurniture(Cat cat) {
            super(cat);
        }

        private static boolean furniture(BlockState s) {
            return s.is(CatPicnic.BOX.get()) || s.is(CatPicnic.TREE.get()) || s.is(CatPicnic.POST.get());
        }

        private BlockState state() {
            return this.cat.level().getBlockState(this.target);
        }

        @Override
        protected Optional<BlockPos> search() {
            // a box is irresistible, everything else now and then
            Optional<BlockPos> box = this.nearest(this.cat.blockPosition(), 8, s -> s.is(CatPicnic.BOX.get()));
            if (box.isPresent() && this.cat.getRandom().nextInt(3) == 0) return box;
            return this.cat.getRandom().nextInt(10) == 0 ? this.nearest(this.cat.blockPosition(), 8, UseFurniture::furniture) : Optional.empty();
        }

        @Override
        protected boolean stillValid(BlockState state) {
            return furniture(state);
        }

        @Override
        protected double height() {
            return this.target != null && this.state().is(CatPicnic.TREE.get()) ? 1.0 : 0.07;
        }

        @Override
        protected boolean standsOnTarget() {
            return this.target == null || !this.state().is(CatPicnic.POST.get());
        }

        @Override
        protected boolean stay(ServerLevel level) {
            if (this.state().is(CatPicnic.POST.get())) {
                this.cat.getLookControl().setLookAt(Vec3.atCenterOf(this.target));
                if (this.arrivedFor % this.adjustedTickDelay(8) == 0) {
                    this.cat.playSound(SoundEvents.WOOL_HIT, 1.0F, 1.6F);
                    level.sendParticles(ParticleTypes.POOF, this.target.getX() + 0.5, this.target.getY() + 0.5,
                            this.target.getZ() + 0.5, 1, 0.1, 0.1, 0.1, 0.0);
                }
                return this.arrivedFor < this.adjustedTickDelay(80);
            }
            this.cat.setInSittingPose(true);
            return this.arrivedFor < this.adjustedTickDelay(600);
        }
    }

    static class ChaseYarn extends Goal {
        private final Cat cat;
        private ItemEntity yarn;
        private int bats;
        private int time;
        private int cooldown;

        ChaseYarn(Cat cat) {
            this.cat = cat;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.cat.isOrderedToSit() || this.cooldown-- > 0) return false;
            this.cooldown = this.adjustedTickDelay(10);
            List<ItemEntity> found = this.cat.level().getEntitiesOfClass(ItemEntity.class, this.cat.getBoundingBox().inflate(12),
                    i -> i.getItem().is(CatPicnic.YARN.get()));
            this.yarn = found.isEmpty() ? null : found.getFirst();
            return this.yarn != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.yarn.isAlive() && this.bats < 6 && this.time < this.adjustedTickDelay(400) && !this.cat.isOrderedToSit();
        }

        @Override
        public void start() {
            this.bats = 0;
            this.time = 0;
            this.cat.setInSittingPose(false);
        }

        @Override
        public void tick() {
            this.time++;
            this.cat.getLookControl().setLookAt(this.yarn);
            if (this.cat.distanceToSqr(this.yarn) > 1.0) {
                if (this.time % 4 == 0) this.cat.getNavigation().moveTo(this.yarn, 1.3);
            } else if (this.yarn.onGround()) {
                double angle = this.cat.getRandom().nextDouble() * Math.PI * 2;
                this.yarn.setDeltaMovement(Math.cos(angle) * 0.25, 0.25, Math.sin(angle) * 0.25);
                this.yarn.needsSync = true;
                this.bats++;
                CatEvents.purr(this.cat);
            }
        }

        @Override
        public void stop() {
            this.cat.getNavigation().stop();
            this.cooldown = this.adjustedTickDelay(300);
        }
    }
}
