package com.lastdiamond.entity;

import com.lastdiamond.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumSet;

/** Финальный босс. Стреляет фишками веером, кричит про инвестиции. */
public class CasinoOwnerEntity extends HostileEntity {
	private final ServerBossBar bar = new ServerBossBar(Text.translatable("entity.lastdiamond.casino_owner"), BossBar.Color.YELLOW, BossBar.Style.NOTCHED_10);
	private int speech;

	public CasinoOwnerEntity(EntityType<? extends HostileEntity> t, World w) { super(t, w); setPersistent(); experiencePoints = 50; }

	public static DefaultAttributeContainer.Builder createAttrs() {
		return HostileEntity.createHostileAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 220)
			.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.27)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 9)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32)
			.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.7)
			.add(EntityAttributes.GENERIC_ARMOR, 6);
	}

	@Override
	protected void initGoals() {
		goalSelector.add(0, new SwimGoal(this));
		goalSelector.add(1, new ChipGoal());
		goalSelector.add(2, new MeleeAttackGoal(this, 1.0, false));
		goalSelector.add(3, new WanderAroundFarGoal(this, 0.7));
		goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 12f));
		targetSelector.add(1, new RevengeGoal(this));
		targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
	}

	private class ChipGoal extends Goal {
		private int cd = 30;
		ChipGoal() { setControls(EnumSet.noneOf(Control.class)); }
		@Override public boolean canStart() {
			LivingEntity t = getTarget();
			return t != null && squaredDistanceTo(t) < 400 && canSee(t);
		}
		@Override public void tick() {
			LivingEntity t = getTarget();
			if (t == null) return;
			if (--cd > 0) return;
			Vec3d d = t.getEyePos().subtract(getEyePos());
			for (int i = -1; i <= 1; i++) {
				ChipProjectileEntity c = new ChipProjectileEntity(getWorld(), CasinoOwnerEntity.this);
				c.setPosition(getX(), getEyeY() - 0.2, getZ());
				Vec3d r = d.rotateY(i * 0.15f);
				c.setVelocity(r.x, r.y, r.z, 1.4f, 2f);
				getWorld().spawnEntity(c);
			}
			cd = getHealth() < getMaxHealth() / 2 ? 25 : 40;
		}
	}

	private void shout(String key) {
		for (PlayerEntity p : getWorld().getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(40), x -> true))
			p.sendMessage(Text.translatable(key), false);
	}

	@Override
	public boolean damage(DamageSource s, float a) {
		boolean r = super.damage(s, a);
		if (r && !getWorld().isClient && speech <= 0) { speech = 100; shout("msg.lastdiamond.boss." + random.nextInt(4)); }
		return r;
	}

	@Override
	public void tick() {
		super.tick();
		if (!getWorld().isClient) {
			bar.setPercent(getHealth() / getMaxHealth());
			if (speech > 0) speech--;
		}
	}

	@Override public void onStartedTrackingBy(ServerPlayerEntity p) { super.onStartedTrackingBy(p); bar.addPlayer(p); }
	@Override public void onStoppedTrackingBy(ServerPlayerEntity p) { super.onStoppedTrackingBy(p); bar.removePlayer(p); }

	@Override
	public void onDeath(DamageSource s) {
		super.onDeath(s);
		if (getWorld() instanceof ServerWorld sw) {
			bar.clearPlayers();
			Liberation.liberate(sw, getBlockPos());
			dropStack(new ItemStack(ModItems.CHIP, 40));
			dropStack(new ItemStack(ModItems.ACE_CARD));
			dropStack(new ItemStack(Items.DIAMOND, 3));
			shout("msg.lastdiamond.boss_dead");
		}
	}
}
