package com.lastdiamond.entity;

import com.lastdiamond.ModEntities;
import com.lastdiamond.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

public class DiceEntity extends ThrownItemEntity {
	private int lucky;

	public DiceEntity(EntityType<? extends ThrownItemEntity> t, World w) { super(t, w); }
	public DiceEntity(World w, LivingEntity owner) { super(ModEntities.DICE, owner, w); }

	public void setLucky(int l) { lucky = l; }
	@Override protected Item getDefaultItem() { return ModItems.DICE; }

	@Override
	protected void onEntityHit(EntityHitResult r) {
		super.onEntityHit(r);
		if (getWorld().isClient) return;
		int roll = 1 + random.nextInt(6);
		for (int i = 0; i < lucky; i++) roll = Math.max(roll, 1 + random.nextInt(6));
		float dmg = roll * 1.5f + (roll == 6 ? 4f : 0f);
		r.getEntity().damage(getDamageSources().thrown(this, getOwner()), dmg);
		((ServerWorld) getWorld()).spawnParticles(roll == 6 ? ParticleTypes.CRIT : ParticleTypes.SMOKE,
			r.getEntity().getX(), r.getEntity().getBodyY(0.6), r.getEntity().getZ(), roll == 6 ? 12 : 4, 0.25, 0.25, 0.25, 0.1);
		if (getOwner() instanceof PlayerEntity p) p.sendMessage(Text.translatable("msg.lastdiamond.dice", roll), true);
	}

	@Override
	protected void onCollision(HitResult r) {
		super.onCollision(r);
		if (!getWorld().isClient) discard();
	}
}
