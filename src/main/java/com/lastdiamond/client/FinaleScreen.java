package com.lastdiamond.client;

import com.lastdiamond.net.UiActionC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Финал: орёл или решка. Сохранить $10 000 000 или удвоить. Проигрыш — Game Over, выигрыш/сохранение — титры. */
public class FinaleScreen extends PanelScreen {
	private int flipTicks = -1, outcome = -1, time;

	public FinaleScreen() { super(Text.translatable("gui.lastdiamond.finale.title"), 280, 190); }

	@Override
	protected void init() {
		int x = x0(), y = y0();
		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.finale.keep", String.format("%,d", ClientState.balance)), b -> {
			if (flipTicks < 0) ClientPlayNetworking.send(new UiActionC2S(5, 0, 0));
		}).dimensions(x + 20, y + 140, 240, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.finale.double"), b -> {
			if (flipTicks < 0) { flipTicks = 0; ClientPlayNetworking.send(new UiActionC2S(5, 1, 0)); }
		}).dimensions(x + 20, y + 114, 240, 20).build());
	}

	/** Ответ сервера на удвоение: монетка крутится ещё немного и показывает исход. */
	public void onOutcome(int o) { outcome = o; if (flipTicks < 0) flipTicks = 0; }

	@Override
	public void tick() {
		time++;
		if (flipTicks >= 0 && ++flipTicks > 50 && outcome >= 0) LastDiamondClient.handleEnd(outcome);
	}

	@Override
	protected void drawContent(DrawContext g, int mx, int my) {
		int x = x0(), y = y0(), cx = width / 2;
		g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.finale.text", String.format("%,d", ClientState.balance)), cx, y + 24, 0xFFFFFFFF);
		// монетка: сжимается по ширине, как вращающаяся
		double ang = flipTicks >= 0 ? flipTicks * 0.55 : time * 0.08;
		int w = Math.max(3, (int) Math.abs(Math.cos(ang) * 36));
		boolean heads = Math.cos(ang) >= 0;
		int cy = y + 66 - (flipTicks >= 0 ? (int) (Math.sin(Math.min(flipTicks, 50) / 50.0 * Math.PI) * 18) : 0);
		g.fill(cx - w, cy - 18, cx + w, cy + 18, heads ? 0xFFEBBE28 : 0xFFC89A10);
		g.drawBorder(cx - w, cy - 18, w * 2, 36, 0xFF7A5A00);
		if (w > 14) g.drawCenteredTextWithShadow(textRenderer, heads ? "$" : "★", cx, cy - 4, 0xFF5A3A00);
		if (flipTicks >= 0) g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.finale.flipping"), cx, y + 96, 0xFFFFD54A);
	}
}
