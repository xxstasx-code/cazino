package com.lastdiamond.client;

import com.lastdiamond.net.UiActionC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Измельчитель частей тела: рот — 5 билетов, уши — 5, тело — 20. Вернуть часть можно за ту же цену. */
public class ShredderScreen extends PanelScreen {
	private static final int[] PRICE = {5, 5, 20};
	private int sig = -1;

	public ShredderScreen() { super(Text.translatable("gui.lastdiamond.shredder.title"), 300, 176); }

	private boolean sold(int part) { return (ClientState.flags >> (1 + part) & 1) != 0; }

	@Override
	protected void init() {
		sig = ClientState.flags * 31 + ClientState.tickets;
		int x = x0(), y = y0();
		for (int part = 0; part < 3; part++) {
			final int pt = part;
			boolean s = sold(part);
			addDrawableChild(ButtonWidget.builder(Text.translatable(s ? "gui.lastdiamond.shredder.recover" : "gui.lastdiamond.shredder.sell", PRICE[part]),
				b -> ClientPlayNetworking.send(new UiActionC2S(3, pt, s ? 1 : 0))).dimensions(x + W - 130, y + 34 + part * 32, 120, 20).build());
		}
	}

	@Override public void tick() { if (sig != ClientState.flags * 31 + ClientState.tickets) clearAndInit(); }

	@Override
	protected void drawContent(DrawContext g, int mx, int my) {
		int x = x0(), y = y0();
		g.drawTextWithShadow(textRenderer, Text.translatable("hud.lastdiamond.tickets", ClientState.tickets), x + 10, y + 18, 0xFFFFD54A);
		for (int part = 0; part < 3; part++) {
			int ry = y + 34 + part * 32;
			g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.shredder.part." + part), x + 12, ry + 2, sold(part) ? 0xFFFF8080 : 0xFFFFFFFF);
			g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.shredder.effect." + part), x + 12, ry + 12, 0xFF909090);
		}
		g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.shredder.warn"), width / 2, y + H - 24, 0xFFB06060);
	}
}
