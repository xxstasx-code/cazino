package com.lastdiamond.entity;

import com.lastdiamond.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.world.World;
import com.lastdiamond.net.OpenUiS2C;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

/** Мутный тип из тёмного переулка: торгует белым порошком и сигаретами за золото. */
public class ShadyDealerEntity extends WanderingTraderEntity {
	public ShadyDealerEntity(EntityType<? extends WanderingTraderEntity> t, World w) { super(t, w); setPersistent(); }

	@Override
	protected void initGoals() {
		goalSelector.add(0, new SwimGoal(this));
		goalSelector.add(1, new StopFollowingCustomerGoal(this));
		goalSelector.add(2, new LookAtCustomerGoal(this));
		goalSelector.add(9, new LookAtEntityGoal(this, PlayerEntity.class, 8f));
	}

	@Override
	public ActionResult interactMob(PlayerEntity player, Hand hand) {
		if (!getWorld().isClient && player instanceof ServerPlayerEntity sp) ServerPlayNetworking.send(sp, new OpenUiS2C(1)); // магазин за билеты
		return ActionResult.success(getWorld().isClient);
	}

	@Override
	protected void fillRecipes() {
		TradeOfferList o = getOffers();
		o.add(new TradeOffer(new TradedItem(Items.GOLD_INGOT, 3), new ItemStack(ModItems.WHITE_POWDER, 1), 99, 0, 0f));
		o.add(new TradeOffer(new TradedItem(Items.GOLD_INGOT, 1), new ItemStack(ModItems.CIGARETTE, 3), 99, 0, 0f));
	}
}
