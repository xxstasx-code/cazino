package com.lastdiamond.item;

import com.lastdiamond.Enchants;
import com.lastdiamond.entity.DiceEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/** Кости судьбы: урон решает бросок d6. */
public class DiceItem extends Item {
	public DiceItem(Settings s) { super(s); }

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (!world.isClient) {
			DiceEntity d = new DiceEntity(world, player);
			d.setLucky(Enchants.level(world, Enchants.LUCKY, stack));
			d.setVelocity(player, player.getPitch(), player.getYaw(), 0f, 1.6f, 1f);
			world.spawnEntity(d);
			stack.damage(1, player, LivingEntity.getSlotForHand(hand));
		}
		world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.PLAYERS, 0.7f, 1.2f);
		player.getItemCooldownManager().set(this, 12);
		return TypedActionResult.success(stack, world.isClient());
	}

	@Override public int getEnchantability() { return 15; }

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.translatable("item.lastdiamond.dice.desc"));
	}
}
