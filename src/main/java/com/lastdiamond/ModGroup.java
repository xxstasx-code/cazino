package com.lastdiamond;

import net.minecraft.item.EnchantedBookItem;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.text.Text;

import java.util.List;

public class ModGroup {
	public static final ItemGroup GROUP = Registry.register(Registries.ITEM_GROUP, LastDiamond.id("main"),
		FabricItemGroup.builder()
			.displayName(Text.translatable("itemGroup.lastdiamond"))
			.icon(() -> new ItemStack(ModItems.CHIP))
			.entries((ctx, e) -> {
				e.add(ModItems.CHIP);
				e.add(ModItems.PLAYING_CARD);
				e.add(ModItems.ACE_CARD);
				e.add(ModItems.DICE);
				e.add(ModItems.CHIP_LAUNCHER);
				e.add(ModItems.CUE);
				e.add(ModItems.BOUNCER_BAT);
				e.add(ModItems.CHIP_STACK);
				e.add(ModItems.GOLDEN_KEY);
				e.add(ModItems.WHITE_POWDER);
				e.add(ModItems.CIGARETTE);
				e.add(ModItems.CELL_KEY);
				e.add(ModItems.GOLDEN_CONTRACT);
				e.add(ModItems.OLD_BOOT);
				e.add(ModItems.RETRY_NOTE);
				e.add(ModItems.SLOT_MACHINE);
				e.add(ModItems.PLINKO);
				e.add(ModItems.BLACKJACK);
				e.add(ModItems.ROULETTE);
				e.add(ModItems.CASHIER);
				e.add(ModItems.ROULETTE_LAYOUT);
				e.add(ModItems.POKER);
				e.add(ModItems.UPGRADER);
				e.add(ModItems.NEON_SIGN);
				e.add(ModItems.DEBT_BOOK);
				e.add(ModItems.CROUPIER_EGG);
				e.add(ModItems.OWNER_EGG);
				e.add(ModItems.PRISONER_EGG);
				e.add(ModItems.GUARD_EGG);
				e.add(ModItems.SHADY_EGG);
				ctx.lookup().getOptionalWrapper(RegistryKeys.ENCHANTMENT).ifPresent(w -> {
					for (var key : Enchants.ALL) {
						w.getOptional(key).ifPresent(en -> {
							for (int l = 1; l <= en.value().getMaxLevel(); l++)
								e.add(EnchantedBookItem.forEnchantment(new EnchantmentLevelEntry(en, l)));
						});
					}
				});
			}).build());

	public static void init() {}
}
