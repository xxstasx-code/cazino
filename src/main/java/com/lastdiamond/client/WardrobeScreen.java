package com.lastdiamond.client;

import com.lastdiamond.Economy;
import com.lastdiamond.net.UiActionC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Гардероб: смена образа по частям (голова, тело, ноги, ботинки) — окрашенная кожаная одежда. */
public class WardrobeScreen extends PanelScreen {
	public WardrobeScreen() { super(Text.translatable("gui.lastdiamond.wardrobe.title"), 260, 190); }

	@Override
	protected void init() {
		int x = x0(), y = y0(), n = Economy.COLORS.length;
		for (int part = 0; part < 4; part++) {
			final int pt = part;
			addDrawableChild(ButtonWidget.builder(Text.literal("◀"), b -> change(pt, -1, n)).dimensions(x + 120, y + 34 + part * 30, 24, 20).build());
			addDrawableChild(ButtonWidget.builder(Text.literal("▶"), b -> change(pt, 1, n)).dimensions(x + 226, y + 34 + part * 30, 24, 20).build());
		}
	}

	private void change(int part, int d, int n) {
		int v = (ClientState.cos[part] + d + n) % n;
		ClientState.cos[part] = v;
		ClientPlayNetworking.send(new UiActionC2S(2, part, v));
	}

	@Override
	protected void drawContent(DrawContext g, int mx, int my) {
		int x = x0(), y = y0();
		for (int part = 0; part < 4; part++) {
			int ry = y + 34 + part * 30, v = ClientState.cos[part];
			g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.wardrobe.part." + part), x + 12, ry + 6, 0xFFFFFFFF);
			if (v > 0) g.fill(x + 148, ry + 2, x + 162, ry + 18, 0xFF000000 | Economy.COLORS[v]);
			g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.wardrobe.color." + v), x + 192, ry + 6, 0xFFFFD54A);
		}
		g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.wardrobe.hint"), width / 2, y + H - 22, 0xFF909090);
	}
}
