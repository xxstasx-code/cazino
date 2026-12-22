package com.lastdiamond;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/** Автоматы иногда выплёвывают оружие: 5% за игру (+10% с Screwdriver). */
public class WeaponDrops {
	public static void roll(ServerPlayerEntity p) {
		CasinoData.PlayerData d = Economy.pd(p);
		double chance = 0.05 + (d.screwdriver ? 0.10 : 0);
		if (p.getRandom().nextDouble() >= chance) return;
		Item[] pool = {ModItems.PLAYING_CARD, ModItems.PLAYING_CARD, ModItems.DICE, ModItems.CUE, ModItems.CHIP_LAUNCHER, ModItems.BOUNCER_BAT, ModItems.ACE_CARD};
		Item it = pool[p.getRandom().nextInt(pool.length)];
		p.getInventory().offerOrDrop(new ItemStack(it));
		p.sendMessage(Text.translatable("msg.lastdiamond.weapon_drop", new ItemStack(it).getName()), false);
	}
}
