package com.lastdiamond.item;

import com.lastdiamond.Enchants;
import com.lastdiamond.ModItems;
import com.lastdiamond.SlotLogic;
import com.lastdiamond.entity.ChipProjectileEntity;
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

/** Фишкомёт: стреляет фишками из инвентаря. */
public class ChipLauncherItem extends Item {
	public ChipLauncherItem(Settings s) { super(s); }

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		int dbl = Enchants.level(world, Enchants.DOUBLE, stack);
		int allIn = Enchants.level(world, Enchants.ALLIN, stack);
		int shots = 1 + dbl;
		int cost = shots + 2 * allIn;
		if (!player.isCreative() && SlotLogic.countItem(player, ModItems.CHIP) < cost) {
			if (!world.isClient) player.sendMessage(Text.translatable("msg.lastdiamond.launcher_empty"), true);
			return TypedActionResult.fail(stack);
		}
		if (!world.isClient) {
			if (!player.isCreative()) SlotLogic.takeItem(player, ModItems.CHIP, cost);
			for (int i = 0; i < shots; i++) {
				ChipProjectileEntity c = new ChipProjectileEntity(world, player);
				c.setDamage(6f + 4f * allIn);
				c.setVelocity(player, player.getPitch(), player.getYaw() + (i - (shots - 1) / 2f) * 6f, 0f, 2.2f, 0.8f);
				world.spawnEntity(c);
			}
			stack.damage(1, player, LivingEntity.getSlotForHand(hand));
		}
		if (!world.isClient && world instanceof net.minecraft.server.world.ServerWorld sw) { // вспышка выстрела
			net.minecraft.util.math.Vec3d look = player.getRotationVec(1f), mz = player.getEyePos().add(look.multiply(1.2));
			sw.spawnParticles(net.minecraft.particle.ParticleTypes.FLAME, mz.x, mz.y - 0.15, mz.z, 6, 0.05, 0.05, 0.05, 0.02);
			sw.spawnParticles(net.minecraft.particle.ParticleTypes.SMOKE, mz.x, mz.y - 0.15, mz.z, 4, 0.05, 0.05, 0.05, 0.01);
			sw.spawnParticles(net.minecraft.particle.ParticleTypes.CRIT, mz.x, mz.y - 0.15, mz.z, 5, 0.2, 0.2, 0.2, 0.2);
		}
		world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_ARROW_SHOOT, SoundCategory.PLAYERS, 0.8f, 1.6f);
		player.getItemCooldownManager().set(this, 14);
		return TypedActionResult.success(stack, world.isClient());
	}

	@Override public int getEnchantability() { return 15; }

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.translatable("item.lastdiamond.chip_launcher.desc"));
	}
}
