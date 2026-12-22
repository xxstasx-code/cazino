package com.lastdiamond.item;

import com.lastdiamond.*;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/** Усиливающие предметы как в оригинале. kind: 0 Angel's Reel, 1 Devil's Reel, 2 Screwdriver, 3 Golden Chip, 4 Taser, 5 Quota Gun, 6 Gambler's Confidence, 7 Holy Statue, 8 Bonus Draw, 9 Mystery Box. */
public class PowerItem extends Item {
	private static final String[] IDS = {"angel_reel", "devil_reel", "screwdriver", "golden_chip", "taser", "quota_gun", "gamblers_confidence", "holy_statue", "bonus_draw", "mystery_box"};
	private final int kind;

	public PowerItem(Settings s, int kind) { super(s); this.kind = kind; }

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (world.isClient || !(user instanceof ServerPlayerEntity p)) return TypedActionResult.success(stack, world.isClient());
		if (!apply(p, kind)) return TypedActionResult.fail(stack);
		if (!p.isCreative()) stack.decrement(1);
		Economy.hud(p);
		return TypedActionResult.success(stack);
	}

	private static boolean apply(ServerPlayerEntity p, int k) {
		CasinoData.PlayerData d = Economy.pd(p);
		switch (k) {
			case 0 -> p.addStatusEffect(new StatusEffectInstance(ModEffects.FORTUNE, 2400));
			case 1 -> d.devilNext = true;
			case 2 -> d.screwdriver = true;
			case 3 -> p.addStatusEffect(new StatusEffectInstance(ModEffects.LAST_CHANCE, 24000));
			case 4 -> d.taser = true;
			case 5 -> { // Quota Gun: продаёт часть тела за 33% квоты
				int bit = (d.partsSold & 1) == 0 ? 1 : (d.partsSold & 2) == 0 ? 2 : (d.partsSold & 4) == 0 ? 4 : 0;
				if (bit == 0) { p.sendMessage(Text.translatable("msg.lastdiamond.no_parts"), true); return false; }
				d.partsSold |= bit;
				Economy.add(p, Economy.quota(d.day) / 3);
				Economy.applyParts(p);
			}
			case 6 -> d.confidence = true;
			case 7 -> p.addStatusEffect(new StatusEffectInstance(ModEffects.HOLY, 1200));
			case 8 -> d.bonusDraw = true;
			case 9 -> { // Mystery Box: любой усиливающий предмет
				int r = p.getRandom().nextInt(9);
				p.getInventory().offerOrDrop(new ItemStack(Shop.item(IDS[r])));
				p.sendMessage(Text.translatable("msg.lastdiamond.box_got", new ItemStack(Shop.item(IDS[r])).getName()), false);
			}
			default -> { return false; }
		}
		CasinoData.get(p.server).markDirty();
		return true;
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.translatable("item.lastdiamond." + IDS[kind] + ".desc"));
	}
}
