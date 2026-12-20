package com.lastdiamond;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.World;

import java.util.List;

public class Enchants {
	private static RegistryKey<Enchantment> k(String n) { return RegistryKey.of(RegistryKeys.ENCHANTMENT, LastDiamond.id(n)); }

	// карты
	public static final RegistryKey<Enchantment> HOMING = k("homing");
	public static final RegistryKey<Enchantment> SHARP = k("sharp_deal");
	public static final RegistryKey<Enchantment> ROYAL = k("royal_flush");
	public static final RegistryKey<Enchantment> MARKED = k("marked");
	// кости
	public static final RegistryKey<Enchantment> LUCKY = k("lucky_six");
	// фишкомёт
	public static final RegistryKey<Enchantment> DOUBLE = k("double_down");
	public static final RegistryKey<Enchantment> ALLIN = k("all_in");
	// кий и бита
	public static final RegistryKey<Enchantment> CAROM = k("carom");
	public static final RegistryKey<Enchantment> BOUNCER = k("bouncer");

	public static final List<RegistryKey<Enchantment>> ALL = List.of(HOMING, SHARP, ROYAL, MARKED, LUCKY, DOUBLE, ALLIN, CAROM, BOUNCER);

	public static int level(World w, RegistryKey<Enchantment> key, ItemStack stack) {
		return w.getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(key)
			.map(e -> EnchantmentHelper.getLevel(e, stack)).orElse(0);
	}
}
