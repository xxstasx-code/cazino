package com.lastdiamond.entity;

import com.lastdiamond.ModEntities;
import com.lastdiamond.ModItems;
import net.minecraft.entity.*;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;

/** Летит вперёд, пронзает всех на пути, затем возвращается к владельцу. Автонаведение — чарами. */
public class ThrownCardEntity extends ProjectileEntity implements FlyingItemEntity {
	private static final TrackedData<ItemStack> STACK = DataTracker.registerData(ThrownCardEntity.class, TrackedDataHandlerRegistry.ITEM_STACK);
	private static final int OUT_TICKS = 14;
	private float dmg = 5;
	private int homing, sharp, marked, ticks;
	private boolean returning;
	private final Set<Integer> hit = new HashSet<>();

	public ThrownCardEntity(EntityType<? extends ThrownCardEntity> t, World w) { super(t, w); noClip = true; }

	public ThrownCardEntity(World w, LivingEntity owner, ItemStack stack, float dmg, int homing, int sharp, int marked) {
		this(ModEntities.THROWN_CARD, w);
		setOwner(owner);
		setPosition(owner.getX(), owner.getEyeY() - 0.15, owner.getZ());
		dataTracker.set(STACK, stack);
		this.dmg = dmg; this.homing = homing; this.sharp = sharp; this.marked = marked;
	}

	@Override protected void initDataTracker(DataTracker.Builder b) { b.add(STACK, new ItemStack(ModItems.PLAYING_CARD)); }
	@Override public ItemStack getStack() { return dataTracker.get(STACK); }
	@Override public boolean shouldSave() { return false; }

	@Override
	public void tick() {
		super.tick();
		World w = getWorld();
		if (w.isClient && age % 2 == 0) w.addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), 0, 0, 0);
		if (!w.isClient) {
			Entity owner = getOwner();
			if (owner == null || !owner.isAlive() || ticks > 140) { discard(); return; }
			ticks++;
			Vec3d v = getVelocity();
			if (!returning) {
				if (homing > 0) v = steer(v);
				BlockPos next = BlockPos.ofFloored(getPos().add(v));
				if (ticks >= OUT_TICKS || !w.getBlockState(next).getCollisionShape(w, next).isEmpty()) { returning = true; hit.clear(); }
			}
			if (returning) {
				Vec3d to = owner.getPos().add(0, owner.getHeight() * 0.6, 0).subtract(getPos());
				if (to.length() < 1.3) { discard(); return; }
				v = to.normalize().multiply(1.7);
			}
			setVelocity(v);
			velocityModified = true;
			for (Entity t : w.getOtherEntities(this, getBoundingBox().expand(0.5), e ->
				e instanceof LivingEntity && e.isAlive() && e != owner && !hit.contains(e.getId())
					&& !(e instanceof PrisonerEntity p && p.isOwnedBy(owner)))) {
				hit.add(t.getId());
				t.timeUntilRegen = 0; // каждая карта веера бьёт отдельно
				t.damage(getDamageSources().thrown(this, owner), dmg + 1.5f * sharp);
				if (marked > 0 && t instanceof LivingEntity le) {
					le.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 100));
					le.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, marked - 1));
				}
				((ServerWorld) w).spawnParticles(ParticleTypes.CRIT, t.getX(), t.getBodyY(0.5), t.getZ(), 6, 0.2, 0.2, 0.2, 0.1);
			}
		}
		setPosition(getPos().add(getVelocity()));
	}

	private Vec3d steer(Vec3d v) {
		LivingEntity best = null;
		double bd = Double.MAX_VALUE;
		for (LivingEntity e : getWorld().getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(10),
			x -> x instanceof Monster && x.isAlive() && !hit.contains(x.getId()))) {
			double d = e.squaredDistanceTo(this);
			if (d < bd) { bd = d; best = e; }
		}
		if (best == null) return v;
		Vec3d want = best.getPos().add(0, best.getHeight() / 2, 0).subtract(getPos()).normalize();
		return v.normalize().add(want.multiply(0.45 * homing)).normalize().multiply(1.8);
	}
}
