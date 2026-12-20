package com.lastdiamond;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Цепочки улучшения. Шанс ≥70% — на 1 ступень, 40–69% — на 2, 15–39% — на 3, меньше — на 4 (если хватает цепочки). */
public class Upgrades {
	private static final List<List<Item>> CHAINS = new ArrayList<>();
	private static void add(Item... items) { CHAINS.add(List.of(items)); }

	static {
		add(Items.WOODEN_SWORD, Items.STONE_SWORD, Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD);
		add(Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE);
		add(Items.WOODEN_AXE, Items.STONE_AXE, Items.IRON_AXE, Items.DIAMOND_AXE, Items.NETHERITE_AXE);
		add(Items.WOODEN_SHOVEL, Items.STONE_SHOVEL, Items.IRON_SHOVEL, Items.DIAMOND_SHOVEL, Items.NETHERITE_SHOVEL);
		add(Items.WOODEN_HOE, Items.STONE_HOE, Items.IRON_HOE, Items.DIAMOND_HOE, Items.NETHERITE_HOE);
		add(Items.LEATHER_HELMET, Items.CHAINMAIL_HELMET, Items.IRON_HELMET, Items.DIAMOND_HELMET, Items.NETHERITE_HELMET);
		add(Items.LEATHER_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE, Items.IRON_CHESTPLATE, Items.DIAMOND_CHESTPLATE, Items.NETHERITE_CHESTPLATE);
		add(Items.LEATHER_LEGGINGS, Items.CHAINMAIL_LEGGINGS, Items.IRON_LEGGINGS, Items.DIAMOND_LEGGINGS, Items.NETHERITE_LEGGINGS);
		add(Items.LEATHER_BOOTS, Items.CHAINMAIL_BOOTS, Items.IRON_BOOTS, Items.DIAMOND_BOOTS, Items.NETHERITE_BOOTS);
		add(Items.COAL, Items.COPPER_INGOT, Items.IRON_INGOT, Items.GOLD_INGOT, Items.EMERALD, Items.DIAMOND, Items.NETHERITE_INGOT);
		add(Items.POTATO, Items.BAKED_POTATO, Items.GOLDEN_CARROT, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE);
		add(ModItems.OLD_BOOT, Items.LEATHER_BOOTS, Items.IRON_BOOTS);
		add(ModItems.PLAYING_CARD, ModItems.ACE_CARD);
		add(ModItems.DICE, ModItems.CHIP_LAUNCHER);
		add(ModItems.CUE, ModItems.BOUNCER_BAT);
		add(ModItems.CHIP, ModItems.CHIP_STACK, ModItems.GOLDEN_KEY);
	}

	public static int jump(int chance) { return chance >= 70 ? 1 : chance >= 40 ? 2 : chance >= 15 ? 3 : 4; }

	public static ItemStack preview(ItemStack in, int chance) {
		if (in.isEmpty()) return ItemStack.EMPTY;
		for (List<Item> chain : CHAINS) {
			int i = chain.indexOf(in.getItem());
			if (i < 0 || i == chain.size() - 1) continue;
			return new ItemStack(chain.get(Math.min(chain.size() - 1, i + jump(chance))));
		}
		return ItemStack.EMPTY;
	}
}
