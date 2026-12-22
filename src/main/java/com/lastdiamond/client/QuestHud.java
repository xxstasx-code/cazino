package com.lastdiamond.client;

import com.lastdiamond.LastDiamond;
import com.lastdiamond.Quests;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Принятые квесты и долг — в левом верхнем углу; скример на весь экран. */
public class QuestHud {
	private static final Identifier SCREAMER = LastDiamond.id("textures/gui/screamer.png");

	public static void init() {
		HudRenderCallback.EVENT.register((DrawContext g, net.minecraft.client.render.RenderTickCounter tc) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.options.hudHidden || mc.player == null) return;
			var tr = mc.textRenderer;
			int sw = mc.getWindow().getScaledWidth();
			String bal = "$" + String.format("%,d", ClientState.balance);
			g.drawTextWithShadow(tr, bal, sw - tr.getWidth(bal) - 6, 6, 0xFF7CFF7C);
			Text tk = Text.translatable("hud.lastdiamond.tickets", ClientState.tickets);
			g.drawTextWithShadow(tr, tk, sw - tr.getWidth(tk) - 6, 17, 0xFFFFD54A);
			if (ClientState.inRun()) {
				int sec = ClientState.secondsLeft;
				boolean ok = ClientState.balance >= ClientState.quota;
				Text q = Text.translatable("hud.lastdiamond.quota", ClientState.day(), String.format("%,d", ClientState.quota), sec / 60, String.format("%02d", sec % 60));
				g.drawCenteredTextWithShadow(tr, q, sw / 2, 6, ok ? 0xFF7CFF7C : 0xFFFF8080);
			}
			int y = 6;
			for (int i = 0; i < Quests.COUNT; i++) {
				if (ClientState.qState[i] != 1) continue;
				Text t = Text.translatable("hud.lastdiamond.quest", Text.translatable("quest.lastdiamond." + i), ClientState.qProg[i], Quests.TARGET[i]);
				g.drawTextWithShadow(mc.textRenderer, t, 6, y, 0xFFFFD54A);
				y += 11;
			}
			if (ClientState.debt > 0)
				g.drawTextWithShadow(mc.textRenderer, Text.translatable("hud.lastdiamond.debt", ClientState.debt, ClientState.daysLeft), 6, y, 0xFFFF5050);
			if (ClientState.screamer > 0 && ClientState.screamer % 4 != 0) {
				int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
				g.drawTexture(SCREAMER, 0, 0, w, h, 0, 0, 128, 128, 128, 128);
			}
		});
	}
}
