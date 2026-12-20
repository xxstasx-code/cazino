package com.lastdiamond.entity;

import com.lastdiamond.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Скелет-крупье: периодически шулерит. Поймай его вовремя (ПКМ) — он позовёт охрану, но выронит Золотой контракт. */
public class CroupierEntity extends PathAwareEntity {
	private static final TrackedData<Boolean> CHEATING = DataTracker.registerData(CroupierEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private int timer = 200;
	private boolean reformed, contractGiven;

	public CroupierEntity(EntityType<? extends PathAwareEntity> t, World w) { super(t, w); setPersistent(); }

	public static DefaultAttributeContainer.Builder createAttrs() {
		return MobEntity.createMobAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 30)
			.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25);
	}

	@Override protected void initDataTracker(DataTracker.Builder b) { super.initDataTracker(b); b.add(CHEATING, false); }

	@Override
	protected void initGoals() {
		goalSelector.add(1, new SwimGoal(this));
		goalSelector.add(4, new WanderAroundGoal(this, 0.5, 300));
		goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 8f));
	}

	public boolean isCheating() { return dataTracker.get(CHEATING); }

	public void reform() {
		reformed = true;
		dataTracker.set(CHEATING, false);
		setCustomName(Text.translatable("entity.lastdiamond.croupier.reformed"));
	}

	@Override
	public void tick() {
		super.tick();
		if (getWorld().isClient) {
			if (isCheating() && random.nextInt(3) == 0)
				getWorld().addParticle(ParticleTypes.SMOKE, getX() + random.nextGaussian() * 0.2, getY() + 1.2, getZ() + random.nextGaussian() * 0.2, 0, 0.02, 0);
			return;
		}
		if (reformed) return;
		if (--timer <= 0) {
			if (isCheating()) { dataTracker.set(CHEATING, false); timer = 200 + random.nextInt(200); }
			else { dataTracker.set(CHEATING, true); timer = 50; }
		}
	}

	@Override
	public ActionResult interactMob(PlayerEntity player, Hand hand) {
		if (getWorld().isClient) return ActionResult.SUCCESS;
		if (reformed) {
			player.sendMessage(Text.translatable("msg.lastdiamond.croupier_fair." + random.nextInt(2)), false);
		} else if (isCheating()) {
			dataTracker.set(CHEATING, false);
			timer = 300;
			player.sendMessage(Text.translatable("msg.lastdiamond.croupier_caught"), false);
			ServerWorld sw = (ServerWorld) getWorld();
			for (int i = 0; i < 2; i++) {
				GuardEntity.spawnAt(sw, getBlockPos().add(random.nextInt(5) - 2, 0, random.nextInt(5) - 2), player, false);
			}
			if (!contractGiven) {
				contractGiven = true;
				dropStack(new ItemStack(ModItems.GOLDEN_CONTRACT));
				player.sendMessage(Text.translatable("msg.lastdiamond.contract_given"), false);
			}
		} else {
			player.sendMessage(Text.translatable("msg.lastdiamond.croupier_chat." + random.nextInt(3)), false);
		}
		return ActionResult.SUCCESS;
	}

	@Override
	public boolean damage(DamageSource s, float a) {
		if (!getWorld().isClient && s.getAttacker() instanceof PlayerEntity p && getWorld() instanceof ServerWorld sw)
			com.lastdiamond.CasinoData.trigger(sw, p, "dealer");
		return super.damage(s, a);
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound n) {
		super.writeCustomDataToNbt(n);
		n.putBoolean("Reformed", reformed);
		n.putBoolean("ContractGiven", contractGiven);
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound n) {
		super.readCustomDataFromNbt(n);
		reformed = n.getBoolean("Reformed");
		contractGiven = n.getBoolean("ContractGiven");
	}
}
