package com.lastdiamond;

import com.lastdiamond.entity.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public class ModEntities {
	public static final EntityType<ThrownCardEntity> THROWN_CARD = reg("thrown_card",
		EntityType.Builder.<ThrownCardEntity>create(ThrownCardEntity::new, SpawnGroup.MISC).dimensions(0.5f, 0.5f).maxTrackingRange(8).trackingTickInterval(1));
	public static final EntityType<ChipProjectileEntity> CHIP_PROJECTILE = reg("chip_projectile",
		EntityType.Builder.<ChipProjectileEntity>create(ChipProjectileEntity::new, SpawnGroup.MISC).dimensions(0.3f, 0.3f).maxTrackingRange(8));
	public static final EntityType<DiceEntity> DICE = reg("dice",
		EntityType.Builder.<DiceEntity>create(DiceEntity::new, SpawnGroup.MISC).dimensions(0.3f, 0.3f).maxTrackingRange(8));
	public static final EntityType<GuardEntity> GUARD = reg("guard",
		EntityType.Builder.create(GuardEntity::new, SpawnGroup.CREATURE).dimensions(0.6f, 1.95f).maxTrackingRange(10));
	public static final EntityType<ShadyDealerEntity> SHADY_DEALER = reg("shady_dealer",
		EntityType.Builder.create(ShadyDealerEntity::new, SpawnGroup.CREATURE).dimensions(0.6f, 1.95f).maxTrackingRange(10));
	public static final EntityType<PrisonerEntity> PRISONER = reg("prisoner",
		EntityType.Builder.create(PrisonerEntity::new, SpawnGroup.CREATURE).dimensions(0.6f, 1.95f).maxTrackingRange(10));
	public static final EntityType<CroupierEntity> CROUPIER = reg("croupier",
		EntityType.Builder.create(CroupierEntity::new, SpawnGroup.CREATURE).dimensions(0.6f, 1.99f).maxTrackingRange(10));
	public static final EntityType<CasinoOwnerEntity> CASINO_OWNER = reg("casino_owner",
		EntityType.Builder.create(CasinoOwnerEntity::new, SpawnGroup.MONSTER).dimensions(0.8f, 2.5f).maxTrackingRange(10));

	private static <T extends net.minecraft.entity.Entity> EntityType<T> reg(String n, EntityType.Builder<T> b) {
		return Registry.register(Registries.ENTITY_TYPE, LastDiamond.id(n), b.build(n));
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(PRISONER, PrisonerEntity.createAttrs());
		FabricDefaultAttributeRegistry.register(CROUPIER, CroupierEntity.createAttrs());
		FabricDefaultAttributeRegistry.register(CASINO_OWNER, CasinoOwnerEntity.createAttrs());
		FabricDefaultAttributeRegistry.register(GUARD, GuardEntity.createAttrs());
		FabricDefaultAttributeRegistry.register(SHADY_DEALER, net.minecraft.entity.mob.MobEntity.createMobAttributes()
			.add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH, 20)
			.add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3));
	}
}
