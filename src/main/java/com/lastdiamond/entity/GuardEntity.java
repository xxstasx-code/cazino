package com.lastdiamond.entity;

import com.lastdiamond.CasinoData;
import com.lastdiamond.ModEntities;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Охранник (или коллектор). Мирный, пока не накоплено 3 триггера. Вызванные ловлей крупье и коллекторы враждебны сразу. */
public class GuardEntity extends PathAwareEntity {
	private boolean forced, collector;

	public GuardEntity(EntityType<? extends PathAwareEntity> t, World w) {
		super(t, w);
		equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
		setEquipmentDropChance(EquipmentSlot.MAINHAND, 0f);
	}

	public static DefaultAttributeContainer.Builder createAttrs() {
		return MobEntity.createMobAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 40)
			.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 28)
			.add(EntityAttributes.GENERIC_ARMOR, 4);
	}

	@Override
	protected void initGoals() {
		goalSelector.add(0, new SwimGoal(this));
		goalSelector.add(2, new MeleeAttackGoal(this, 1.1, false));
		goalSelector.add(6, new WanderAroundGoal(this, 0.4, 200));
		goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 8f));
	}

	public static void spawnAt(ServerWorld w, BlockPos pos, PlayerEntity target, boolean collector) {
		GuardEntity g = ModEntities.GUARD.create(w);
		if (g == null) return;
		g.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0f, 0f);
		g.forced = true; g.collector = collector;
		if (collector) { g.setCustomName(Text.translatable("entity.lastdiamond.collector")); g.setPersistent(); }
		g.setTarget(target);
		w.spawnEntity(g);
	}

	/** Спавн рядом с игроком на подходящей земле (для коллекторов). */
	public static void spawnNear(ServerWorld w, PlayerEntity p, boolean collector) {
		for (int i = 0; i < 12; i++) {
			BlockPos c = p.getBlockPos().add(w.random.nextInt(13) - 6, 0, w.random.nextInt(13) - 6);
			for (int dy = 4; dy >= -4; dy--) {
				BlockPos q = c.up(dy);
				if (w.getBlockState(q).isAir() && w.getBlockState(q.up()).isAir() && !w.getBlockState(q.down()).isAir()
					&& p.squaredDistanceTo(q.getX(), q.getY(), q.getZ()) > 16) { spawnAt(w, q, p, collector); return; }
			}
		}
		spawnAt(w, p.getBlockPos(), p, collector);
	}

	@Override
	public void tick() {
		super.tick();
		if (getWorld().isClient || age % 10 != 0 || getServer() == null) return;
		boolean hostile = forced || CasinoData.get(getServer()).guardsHostile();
		if (hostile) {
			if (getTarget() == null) {
				PlayerEntity pl = getWorld().getClosestPlayer(this, 24);
				if (pl != null && !pl.isCreative() && !pl.isSpectator()) setTarget(pl);
			}
		} else if (getTarget() != null) setTarget(null);
	}

	@Override public boolean canImmediatelyDespawn(double d) { return collector && !isPersistent(); }

	@Override
	public void writeCustomDataToNbt(NbtCompound n) {
		super.writeCustomDataToNbt(n);
		n.putBoolean("Forced", forced); n.putBoolean("Collector", collector);
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound n) {
		super.readCustomDataFromNbt(n);
		forced = n.getBoolean("Forced"); collector = n.getBoolean("Collector");
	}
}
