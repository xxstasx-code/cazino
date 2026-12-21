package com.lastdiamond.client;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.HashMap;
import java.util.Map;

/** Рисует игральные карты и анимацию раздачи: карта вылетает из колоды и переворачивается. */
public class CardArt {
	private static final String[] SUITS = {"♥", "♦", "♣", "♠"};
	private static final String[] RANKS = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"};
	private static final float TRAVEL = 8f, FLIP = 6f;

	private final Map<Integer, Float> start = new HashMap<>();
	private int order;

	public void reset() { start.clear(); order = 0; }

	/** Рисует карту слота key. Новая карта (card ≥ 0, которой раньше не было) вылетает из (fromX, fromY). card < 0 — не рисуется. */
	public void draw(DrawContext g, TextRenderer tr, int key, int card, int x, int y, int w, int h, int fromX, int fromY, float now, boolean mark) {
		if (card < 0) { start.remove(key); return; }
		Float st = start.get(key);
		if (st == null) { st = now + (order++ % 6) * 3f; start.put(key, st); }
		float t = now - st;
		if (t < 0) return; // ещё лежит в колоде
		float travel = Math.min(1f, t / TRAVEL);
		float e = 1f - (1f - travel) * (1f - travel);
		int cx = (int) (fromX + (x - fromX) * e), cy = (int) (fromY + (y - fromY) * e - Math.sin(travel * Math.PI) * 10);
		float flip = Math.max(0f, Math.min(1f, (t - TRAVEL) / FLIP));
		drawCard(g, tr, card, cx, cy, w, h, flip, mark);
	}

	/** flip: 0 рубашка … 1 лицо. */
	public static void drawCard(DrawContext g, TextRenderer tr, int card, int x, int y, int w, int h, float flip, boolean mark) {
		boolean face = flip >= 0.5f && card >= 0;
		float s = face ? (flip - 0.5f) * 2f : 1f - flip * 2f;
		int dw = Math.max(2, (int) (w * s)), dx = x + (w - dw) / 2, ty = mark ? y - 5 : y;
		g.fill(dx, ty, dx + dw, ty + h, face ? 0xFFF5F5F0 : 0xFF2A4FA0);
		g.drawBorder(dx, ty, dw, h, mark ? 0xFFFFD54A : 0xFF000000);
		if (!face) { if (dw > 8) g.fill(dx + 3, ty + 3, dx + dw - 3, ty + h - 3, 0xFF1B3570); return; }
		if (dw < w - 2) return;
		int col = card / 13 < 2 ? 0xFFC81E28 : 0xFF141414;
		g.drawText(tr, RANKS[card % 13], dx + 3, ty + 3, col, false);
		g.drawText(tr, SUITS[card / 13], dx + 3, ty + h / 2 - 1, col, false);
		g.drawText(tr, SUITS[card / 13], dx + w - 10, ty + h - 11, col, false);
	}
}
