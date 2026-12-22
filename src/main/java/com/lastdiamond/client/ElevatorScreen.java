package com.lastdiamond.client;

import com.lastdiamond.net.UiActionC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Лифт: этажи открываются по мере выполнения квоты; 10-й этаж — финал на $10 000 000. */
public class ElevatorScreen extends PanelScreen {
	public ElevatorScreen() { super(Text.translatable("gui.lastdiamond.elevator.title"), 250, 200); }

	@Override
	protected void init() {
		int x = x0(), y = y0(), max = ClientState.maxFloor();
		for (int f = 1; f <= 9; f++) {
			final int fl = f;
			ButtonWidget b = ButtonWidget.builder(Text.translatable("gui.lastdiamond.elevator.floor", f), bb -> go(fl))
				.dimensions(x + 20 + ((f - 1) % 3) * 76, y + 30 + ((f - 1) / 3) * 26, 70, 20).build();
			b.active = f <= max;
			addDrawableChild(b);
		}
		ButtonWidget fin = ButtonWidget.builder(Text.translatable("gui.lastdiamond.elevator.finale"), bb -> go(10)).dimensions(x + 20, y + 112, 224 - 14, 20).build();
		fin.active = (ClientState.flags & 32) != 0;
		addDrawableChild(fin);
		ButtonWidget out = ButtonWidget.builder(Text.translatable("gui.lastdiamond.elevator.exit"), bb -> go(0)).dimensions(x + 20, y + 140, 224 - 14, 20).build();
		out.active = ClientState.balance >= ClientState.quota;
		addDrawableChild(out);
	}

	private void go(int floor) { ClientPlayNetworking.send(new UiActionC2S(4, floor, 0)); close(); }

	@Override
	protected void drawContent(DrawContext g, int mx, int my) {
		int y = y0();
		g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.elevator.quota", String.format("%,d", ClientState.quota), String.format("%,d", ClientState.balance)), width / 2, y + 18, 0xFFFFD54A);
		g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.elevator.hint"), width / 2, y + H - 26, 0xFF909090);
	}
}
