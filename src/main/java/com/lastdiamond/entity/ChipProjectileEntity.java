package com.lastdiamond.entity;

import com.lastdiamond.ModEntities;
import com.lastdiamond.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

public class ChipProjectileEntity extends ThrownItemEntity {
	private float damage = 5f;
	public void setDamage(float d) { damage = d; }

	public ChipProjectileEntity(EntityType<? extends ThrownItemEntity> t, World w) { super(t, w); }
	public ChipProjectileEntity(World w, LivingEntity owner) { super(ModEntities.CHIP_PROJECTILE, owner, w); }

	@Override protected Item getDefaultItem() { return ModItems.CHIP; }

	@Override
	protected void onEntityHit(EntityHitResult r) {
		super.onEntityHit(r);
		if (!getWorld().isClient) r.getEntity().damage(getDamageSources().thrown(this, getOwner()), damage);
	}

	@Override
	protected void onCollision(HitResult r) {
		super.onCollision(r);
		if (!getWorld().isClient) discard();
	}
}
