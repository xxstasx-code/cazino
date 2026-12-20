package com.lastdiamond.item;

import com.lastdiamond.ModEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.util.UseAction;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/** Белый порошок: тошнота + иссушение + «Удача». Сигарета: 50% получить «Последний шанс». Все эффекты — 15 секунд. */
public class DrugItem extends Item {
	private final boolean powder;

	public DrugItem(Settings s, boolean powder) { super(s); this.powder = powder; }

	@Override public UseAction getUseAction(ItemStack stack) { return UseAction.EAT; }
	@Override public int getMaxUseTime(ItemStack stack, LivingEntity user) { return powder ? 20 : 32; }

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		user.setCurrentHand(hand);
		return TypedActionResult.consume(user.getStackInHand(hand));
	}

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
		if (world instanceof ServerWorld sw) {
			if (powder) {
				user.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 300));
				user.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 300));
				user.addStatusEffect(new StatusEffectInstance(ModEffects.FORTUNE, 300));
			} else {
				if (user.getRandom().nextBoolean()) user.addStatusEffect(new StatusEffectInstance(ModEffects.LAST_CHANCE, 300));
				sw.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, user.getX(), user.getEyeY(), user.getZ(), 6, 0.2, 0.1, 0.2, 0.01);
			}
		}
		if (!(user instanceof PlayerEntity p && p.isCreative())) stack.decrement(1);
		return stack;
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.translatable(powder ? "item.lastdiamond.white_powder.desc" : "item.lastdiamond.cigarette.desc"));
	}
}
