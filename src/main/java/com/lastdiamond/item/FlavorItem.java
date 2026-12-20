package com.lastdiamond.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;

import java.util.List;

public class FlavorItem extends Item {
	private final String key;
	public FlavorItem(Settings s, String key) { super(s); this.key = key; }

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.translatable("item.lastdiamond." + key + ".desc"));
	}
}
