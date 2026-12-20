package com.lastdiamond.client;

import com.lastdiamond.Quests;
import com.lastdiamond.net.QuestAcceptC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Доска квестов у Хозяина казино. Принятые квесты показываются в левом верхнем углу. */
public class QuestScreen extends Screen {
	private static final int W = 320, H = 236;
	private int sig;

	public QuestScreen() { super(Text.translatable("gui.lastdiamond.quests.title")); }

	private int signature() {
		int h = 0;
		for (int i = 0; i < Quests.COUNT; i++) h = h * 7 + ClientState.qState[i] * 3 + ClientState.qProg[i];
		return h;
	}

	@Override
	protected void init() {
		sig = signature();
		int x = (width - W) / 2, y = (height - H) / 2;
		for (int i = 0; i < Quests.COUNT; i++) {
			if (ClientState.qState[i] != 0) continue;
			final int id = i;
			addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.quests.accept"), b -> ClientPlayNetworking.send(new QuestAcceptC2S(id)))
				.dimensions(x + W - 78, y + 28 + i * 25, 70, 20).build());
		}
	}

	@Override public boolean shouldPause() { return false; }

	@Override public void tick() { if (signature() != sig) clearAndInit(); }

	@Override
	public void renderBackground(DrawContext g, int mx, int my, float d) {
		super.renderBackground(g, mx, my, d);
		int x = (width - W) / 2, y = (height - H) / 2;
		g.fill(x, y, x + W, y + H, 0xE0150A25);
		g.drawBorder(x, y, W, H, 0xFFFF3DAA);
		g.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 8, 0xFFFFD54A);
		for (int i = 0; i < Quests.COUNT; i++) {
			int ry = y + 28 + i * 25, st = ClientState.qState[i];
			g.drawTextWithShadow(textRenderer, Text.translatable("quest.lastdiamond." + i), x + 8, ry, st == 2 ? 0xFF7CFF7C : 0xFFFFFFFF);
			g.drawTextWithShadow(textRenderer, Text.translatable("quest.lastdiamond." + i + ".desc", Quests.TARGET[i], Quests.REWARD[i]), x + 8, ry + 10, 0xFFA0A0A0);
			if (st == 1) g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.quests.progress", ClientState.qProg[i], Quests.TARGET[i]), x + W - 78, ry + 6, 0xFFFFD54A);
			if (st == 2) g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.quests.done"), x + W - 78, ry + 6, 0xFF7CFF7C);
		}
	}
}
