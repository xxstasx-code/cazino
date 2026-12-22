package com.lastdiamond.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Простая панель в стиле казино для меню квартала и лифта. */
public abstract class PanelScreen extends Screen {
	protected final int W, H;
	protected PanelScreen(Text title, int w, int h) { super(title); W = w; H = h; }
	protected int x0() { return (width - W) / 2; }
	protected int y0() { return (height - H) / 2; }
	@Override public boolean shouldPause() { return false; }

	protected abstract void drawContent(DrawContext g, int mx, int my);

	@Override
	public void renderBackground(DrawContext g, int mx, int my, float d) {
		super.renderBackground(g, mx, my, d);
		int x = x0(), y = y0();
		g.fill(x, y, x + W, y + H, 0xF0150A25);
		g.drawBorder(x, y, W, H, 0xFFFF3DAA);
		g.drawBorder(x + 2, y + 2, W - 4, H - 4, 0xFFEBBE28);
		g.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 8, 0xFFFFD54A);
		drawContent(g, mx, my);
	}
}
