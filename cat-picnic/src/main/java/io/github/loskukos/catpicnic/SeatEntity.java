package io.github.loskukos.catpicnic;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/** Invisible entity a player rides while sitting on the blanket. */
public class SeatEntity extends Entity {
    /** Seconds spent here next to another sitting player. */
    int together;

    public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static boolean sit(ServerLevel level, BlockPos pos, Player player) {
        if (!level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty()) return false;
        SeatEntity seat = new SeatEntity(CatPicnic.SEAT.get(), level);
        seat.setPos(pos.getX() + 0.5, pos.getY() + 0.07, pos.getZ() + 0.5);
        level.addFreshEntity(seat);
        return player.startRiding(seat);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()
                && (this.getPassengers().isEmpty() || !this.level().getBlockState(this.blockPosition()).is(CatPicnic.BLANKET.get()))) {
            this.ejectPassengers();
            this.discard();
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
