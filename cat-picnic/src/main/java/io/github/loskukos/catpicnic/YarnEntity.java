package io.github.loskukos.catpicnic;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/** A thrown ball of yarn turns back into an item where it lands, so cats can bat it around. */
public class YarnEntity extends ThrowableItemProjectile {
    public YarnEntity(EntityType<? extends YarnEntity> type, Level level) {
        super(type, level);
    }

    public YarnEntity(Level level, LivingEntity owner, ItemStack stack) {
        super(CatPicnic.YARN_ENTITY.get(), owner, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return CatPicnic.YARN.get();
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!this.level().isClientSide()) {
            ItemEntity item = new ItemEntity(this.level(), this.getX(), this.getY() + 0.1, this.getZ(),
                    new ItemStack(CatPicnic.YARN.get()), 0, 0.1, 0);
            item.setPickUpDelay(100);
            this.level().addFreshEntity(item);
            this.discard();
        }
    }
}
