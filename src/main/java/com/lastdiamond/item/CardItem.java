package com.lastdiamond.item;

import com.lastdiamond.Enchants;
import com.lastdiamond.entity.ThrownCardEntity;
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

/** Веер из 5 карт (+1 за уровень «Роял-флеша»): пронзают цели и возвращаются. Долгий кулдаун. */
public class CardItem extends Item {
	public static final int COOLDOWN = 40;
	public final float damage;

	public CardItem(Settings s, float damage) { super(s); this.damage = damage; }

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (!world.isClient) {
			int homing = Enchants.level(world, Enchants.HOMING, stack);
			int sharp = Enchants.level(world, Enchants.SHARP, stack);
			int marked = Enchants.level(world, Enchants.MARKED, stack);
			int n = 5 + Enchants.level(world, Enchants.ROYAL, stack);
			for (int i = 0; i < n; i++) {
				float off = (i - (n - 1) / 2f) * 9f;
				ThrownCardEntity e = new ThrownCardEntity(world, player, stack.copyWithCount(1), damage, homing, sharp, marked);
				e.setVelocity(player, player.getPitch(), player.getYaw() + off, 0f, 1.8f, 0f);
				world.spawnEntity(e);
			}
			stack.damage(1, player, LivingEntity.getSlotForHand(hand));
		}
		world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.PLAYERS, 0.8f, 1.5f);
		player.getItemCooldownManager().set(this, COOLDOWN);
		return TypedActionResult.success(stack, world.isClient());
	}

	@Override public int getEnchantability() { return 15; }

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.translatable("item.lastdiamond.card.desc"));
	}
}
