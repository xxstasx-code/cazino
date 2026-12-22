package com.lastdiamond;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.List;

/** Магазин мутного типа: предметы за билеты. Цены по ощущению ценности предмета; Mystery Box — фиксированные 10. */
public class Shop {
	public record Entry(String id, int price) {}
	public static final List<Entry> ENTRIES = List.of(
		new Entry("angel_reel", 3), new Entry("devil_reel", 3), new Entry("screwdriver", 3), new Entry("golden_chip", 4),
		new Entry("taser", 4), new Entry("quota_gun", 5), new Entry("gamblers_confidence", 7), new Entry("holy_statue", 7),
		new Entry("bonus_draw", 8), new Entry("mystery_box", 10),
		new Entry("cigarette", 2), new Entry("playing_card", 3), new Entry("dice", 3), new Entry("cue", 4),
		new Entry("white_powder", 4), new Entry("ace_card", 5), new Entry("bouncer_bat", 5), new Entry("chip_launcher", 6));

	public static Item item(String id) { return Registries.ITEM.get(LastDiamond.id(id)); }

	public static void buy(ServerPlayerEntity p, int idx) {
		if (idx < 0 || idx >= ENTRIES.size()) return;
		Entry e = ENTRIES.get(idx);
		CasinoData.PlayerData d = Economy.pd(p);
		if (d.tickets < e.price()) { p.sendMessage(Text.translatable("msg.lastdiamond.no_tickets"), true); return; }
		d.tickets -= e.price();
		CasinoData.get(p.server).markDirty();
		p.getInventory().offerOrDrop(new ItemStack(item(e.id())));
		Economy.hud(p);
	}
}
