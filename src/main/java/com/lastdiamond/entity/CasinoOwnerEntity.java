package com.lastdiamond.entity;

import com.lastdiamond.CasinoData;
import com.lastdiamond.ModItems;
import com.lastdiamond.Quests;
import com.lastdiamond.net.OpenQuestsS2C;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumSet;
import java.util.List;

/**
 * Хозяин казино. Мирный: выдаёт квесты. Босс-файт включается золотым ключом (ПКМ).
 * HP и урон растут с числом игроков рядом.
 */
public class CasinoOwnerEntity extends PathAwareEntity {
	private static final double BASE_HP = 220, BASE_DMG = 9;
	private final ServerBossBar bar = new ServerBossBar(Text.translatable("entity.lastdiamond.casino_owner"), BossBar.Color.YELLOW, BossBar.Style.NOTCHED_10);
	private int speech, lastPlayers = 0;
	private boolean fighting;

	public CasinoOwnerEntity(EntityType<? extends PathAwareEntity> t, World w) {
		super(t, w);
		setPersistent();
		experiencePoints = 50;
		bar.setVisible(false);
	}

	public static DefaultAttributeContainer.Builder createAttrs() {
		return MobEntity.createMobAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, BASE_HP)
			.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.27)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, BASE_DMG)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32)
			.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.7)
			.add(EntityAttributes.GENERIC_ARMOR, 6);
	}

	@Override
	protected void initGoals() {
		goalSelector.add(0, new SwimGoal(this));
		goalSelector.add(1, new ChipGoal());
		goalSelector.add(2, new MeleeAttackGoal(this, 1.0, false));
		goalSelector.add(3, new WanderAroundGoal(this, 0.3, 400));
		goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 12f));
	}

	private class ChipGoal extends Goal {
		private int cd = 30;
		ChipGoal() { setControls(EnumSet.noneOf(Control.class)); }
		@Override public boolean canStart() {
			LivingEntity t = getTarget();
			return fighting && t != null && squaredDistanceTo(t) < 400 && canSee(t);
		}
		@Override public void tick() {
			LivingEntity t = getTarget();
			if (t == null || --cd > 0) return;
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

	private List<PlayerEntity> nearbyPlayers() {
		return getWorld().getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(40), p -> !p.isSpectator() && p.isAlive());
	}

	/** Масштабирует здоровье и урон по числу игроков, сохраняя долю оставшегося здоровья. */
	private void rescale(int n) {
		n = Math.max(1, n);
		float ratio = getHealth() / getMaxHealth();
		getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(BASE_HP * (1 + 0.8 * (n - 1)));
		getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(BASE_DMG * (1 + 0.4 * (n - 1)));
		setHealth(Math.max(1f, ratio * getMaxHealth()));
		lastPlayers = n;
	}

	@Override
	public ActionResult interactMob(PlayerEntity player, Hand hand) {
		if (getWorld().isClient) return ActionResult.SUCCESS;
		ItemStack held = player.getStackInHand(hand);
		if (!fighting && held.isOf(ModItems.GOLDEN_KEY)) {
			held.decrement(1);
			fighting = true;
			bar.setVisible(true);
			lastPlayers = 0;
			rescale(nearbyPlayers().size());
			setHealth(getMaxHealth());
			if (getWorld() instanceof ServerWorld sw) CasinoData.trigger(sw, player, "boss");
			shout("msg.lastdiamond.boss_start");
		} else if (!fighting && player instanceof ServerPlayerEntity sp) {
			Quests.sync(sp);
			ServerPlayNetworking.send(sp, new OpenQuestsS2C());
		} else player.sendMessage(Text.translatable("msg.lastdiamond.boss_busy"), true);
		return ActionResult.SUCCESS;
	}

	private void shout(String key) {
		for (PlayerEntity p : nearbyPlayers()) p.sendMessage(Text.translatable(key), false);
	}

	@Override
	public boolean damage(DamageSource s, float a) {
		if (!fighting && s.getAttacker() != null) return false; // пока не активирован ключом — неуязвим
		boolean r = super.damage(s, a);
		if (r && !getWorld().isClient && speech <= 0) { speech = 100; shout("msg.lastdiamond.boss." + random.nextInt(4)); }
		return r;
	}

	@Override
	public void tick() {
		super.tick();
		if (getWorld().isClient) return;
		if (speech > 0) speech--;
		if (!fighting) return;
		bar.setPercent(getHealth() / getMaxHealth());
		if (age % 100 == 0) {
			int n = nearbyPlayers().size();
			if (n > 0 && n != lastPlayers) rescale(n);
		}
		if (age % 10 == 0 && getTarget() == null) {
			PlayerEntity p = getWorld().getClosestPlayer(this, 32);
			if (p != null && !p.isCreative() && !p.isSpectator()) setTarget(p);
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

	@Override
	public void writeCustomDataToNbt(NbtCompound n) { super.writeCustomDataToNbt(n); n.putBoolean("Fighting", fighting); }

	@Override
	public void readCustomDataFromNbt(NbtCompound n) {
		super.readCustomDataFromNbt(n);
		fighting = n.getBoolean("Fighting");
		bar.setVisible(fighting);
	}
}
