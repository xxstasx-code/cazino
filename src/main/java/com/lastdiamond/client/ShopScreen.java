package com.lastdiamond.client;

import com.lastdiamond.Shop;
import com.lastdiamond.net.UiActionC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/** Магазин мутного типа: предметы за билеты. */
public class ShopScreen extends PanelScreen {
	private static final int PER_PAGE = 6;
	private int page = 0;

	public ShopScreen() { super(Text.translatable("gui.lastdiamond.shop.title"), 320, 214); }

	@Override
	protected void init() {
		int x = x0(), y = y0();
		for (int i = 0; i < PER_PAGE; i++) {
			int idx = page * PER_PAGE + i;
			if (idx >= Shop.ENTRIES.size()) break;
			addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.shop.buy"), b -> ClientPlayNetworking.send(new UiActionC2S(1, idx, 0)))
				.dimensions(x + W - 64, y + 30 + i * 26, 54, 20).build());
		}
		int pages = (Shop.ENTRIES.size() + PER_PAGE - 1) / PER_PAGE;
		addDrawableChild(ButtonWidget.builder(Text.literal("◀"), b -> { page = (page + pages - 1) % pages; clearAndInit(); }).dimensions(x + 10, y + H - 28, 30, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("▶"), b -> { page = (page + 1) % pages; clearAndInit(); }).dimensions(x + W - 40, y + H - 28, 30, 20).build());
	}

	@Override public void tick() { }

	@Override
	protected void drawContent(DrawContext g, int mx, int my) {
		int x = x0(), y = y0();
		g.drawTextWithShadow(textRenderer, Text.translatable("hud.lastdiamond.tickets", ClientState.tickets), x + 10, y + 18, 0xFFFFD54A);
		for (int i = 0; i < PER_PAGE; i++) {
			int idx = page * PER_PAGE + i;
			if (idx >= Shop.ENTRIES.size()) break;
			Shop.Entry e = Shop.ENTRIES.get(idx);
			int ry = y + 30 + i * 26;
			g.drawItem(new ItemStack(Shop.item(e.id())), x + 10, ry + 2);
			g.drawTextWithShadow(textRenderer, Text.translatable("item.lastdiamond." + e.id()), x + 32, ry, 0xFFFFFFFF);
			g.drawTextWithShadow(textRenderer, Text.translatable("item.lastdiamond." + e.id() + ".desc"), x + 32, ry + 10, 0xFF909090);
			g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.shop.price", e.price()), x + W - 130, ry + 5, ClientState.tickets >= e.price() ? 0xFF7CFF7C : 0xFFFF8080);
		}
	}
}
