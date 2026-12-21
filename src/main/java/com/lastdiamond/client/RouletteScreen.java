package com.lastdiamond.client;

import com.lastdiamond.Bets;
import com.lastdiamond.GameLogic;
import com.lastdiamond.net.GameResultS2C;
import com.lastdiamond.net.RouletteBetC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.*;

/**
 * Европейская рулетка (37 карманов): раскладка 3×12 + зеро, дюжины, колонки, шансы 1:1.
 * ЛКМ по клетке — поставить выбранную сумму, ПКМ — снять. Можно делать несколько ставок за спин.
 */
public class RouletteScreen extends CasinoScreen {
	private static final int CW = 20, CH = 16, T = 100;
	private final Map<Integer, Integer> bets = new LinkedHashMap<>(); // ключ = тип*100 + параметр
	private final LinkedList<Integer> history = new LinkedList<>();
	private float animStart = -1;
	private int result = -1, payout, status = -9, resultIndex;
	private ButtonWidget spin;

	public RouletteScreen(BlockPos pos) { super(Text.translatable("gui.lastdiamond.game.title.2"), pos, 312, 236); }

	private int lx() { return x0() + 28; }
	private int ly() { return y0() + 118; }

	@Override
	protected void build() {
		spin = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.roulette.spin"), b -> doSpin()).dimensions(x0() + 150, y0() + H - 28, 70, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.roulette.clear"), b -> bets.clear()).dimensions(x0() + 226, y0() + H - 28, 76, 20).build());
		betControls(y0() + H - 27);
	}

	private boolean spinning() { return waiting || (animStart >= 0 && now() - animStart < T + 20); }

	private void doSpin() {
		if (spinning() || bets.isEmpty()) return;
		List<Integer> flat = new ArrayList<>();
		for (var e : bets.entrySet()) { flat.add(e.getKey() / 100); flat.add(e.getKey() % 100); flat.add(e.getValue()); }
		waiting = true; waitTicks = 0; status = -9; animStart = -1;
		ClientPlayNetworking.send(new RouletteBetC2S(pos, flat));
	}

	@Override
	public void onResult(GameResultS2C r) {
		waiting = false; chips = r.chips(); status = r.status(); payout = r.payout();
		if (r.status() == 0 && !r.data().isEmpty()) {
			result = r.data().get(0);
			for (int i = 0; i < GameLogic.WHEEL.length; i++) if (GameLogic.WHEEL[i] == result) resultIndex = i;
			animStart = now();
			history.addFirst(result); while (history.size() > 8) history.removeLast();
			bets.clear();
		}
	}

	private void toggle(int key, boolean remove) {
		if (spinning()) return;
		if (remove) { bets.remove(key); return; }
		bets.merge(key, Bets.cur(), Integer::sum);
	}

	/** Клетка под курсором → ключ ставки (тип*100+параметр) или -1. */
	private int cellAt(double mx, double my) {
		int x = lx(), y = ly();
		if (mx >= x0() + 8 && mx < x0() + 28 && my >= y && my < y + 3 * CH) return 0;                       // зеро: число 0
		if (mx >= x && mx < x + 12 * CW && my >= y && my < y + 3 * CH) {
			int c = (int) ((mx - x) / CW), r = (int) ((my - y) / CH);
			return 3 * (c + 1) - r;                                                                         // число 1–36
		}
		if (mx >= x + 12 * CW && mx < x + 12 * CW + 28 && my >= y && my < y + 3 * CH) return 800 + (int) ((my - y) / CH); // колонка (0: n%3==1 — нижний ряд)
		int dy = y + 3 * CH + 2;
		if (my >= dy && my < dy + 14 && mx >= x && mx < x + 12 * CW) return 700 + (int) ((mx - x) / (4 * CW)); // дюжина
		int ey = dy + 16;
		if (my >= ey && my < ey + 14 && mx >= x && mx < x + 12 * CW) {
			int i = (int) ((mx - x) / (2 * CW));
			return new int[]{500, 300, 100, 200, 400, 600}[i];                                              // 1–18, чёт, красное, чёрное, нечёт, 19–36
		}
		return -1;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		int k = cellAt(mx, my);
		if (k >= 0 && (button == 0 || button == 1)) {
			// колонки: ряд 0 (верх) = колонка n%3==0 → индекс 2; низ = индекс 0
			if (k >= 800) k = 800 + (2 - (k - 800));
			toggle(k, button == 1);
			return true;
		}
		return super.mouseClicked(mx, my, button);
	}

	private static int colorOf(int n) { return n == 0 ? 0xFF1E7B3A : GameLogic.RED.contains(n) ? 0xFFB01E28 : 0xFF1A1A1A; }

	@Override
	protected void draw(DrawContext g, int mx, int my) {
		spin.active = !spinning() && !bets.isEmpty();
		drawWheel(g);
		// история выпавших
		int hx = x0() + 150;
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.roulette.history"), hx, y0() + 30, 0xFFB0B0B0);
		int i = 0;
		for (int n : history) { g.fill(hx + i * 18, y0() + 42, hx + i * 18 + 16, y0() + 56, colorOf(n)); g.drawCenteredTextWithShadow(textRenderer, "" + n, hx + i * 18 + 8, y0() + 45, 0xFFFFFFFF); i++; }
		boolean done = animStart >= 0 && now() - animStart >= T + 10;
		if (done) {
			g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.roulette.result", result, Text.translatable("gui.lastdiamond.roulette.color." + (result == 0 ? 2 : GameLogic.RED.contains(result) ? 0 : 1))), hx, y0() + 66, 0xFFFFFFFF);
			g.drawTextWithShadow(textRenderer, payout > 0 ? Text.translatable("gui.lastdiamond.game.win", payout) : Text.translatable("gui.lastdiamond.game.lose"), hx, y0() + 80, payout > 0 ? 0xFF7CFF7C : 0xFFFFB0B0);
		} else if (status == -1) g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.nochips"), hx, y0() + 66, 0xFFFFB0B0);
		else if (spinning()) g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.roulette.nomore"), hx, y0() + 66, 0xFFFFD54A);
		else g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.roulette.hint"), hx, y0() + 66, 0xFFB0B0B0);
		// раскладка
		int x = lx(), y = ly();
		g.fill(x0() + 8, y, x0() + 28, y + 3 * CH, colorOf(0));
		g.drawCenteredTextWithShadow(textRenderer, "0", x0() + 18, y + 20, 0xFFFFFFFF);
		chip(g, 0, x0() + 18, y + 24);
		for (int c = 0; c < 12; c++) for (int r = 0; r < 3; r++) {
			int n = 3 * (c + 1) - r, cx = x + c * CW, cy = y + r * CH;
			g.fill(cx, cy, cx + CW, cy + CH, colorOf(n));
			g.drawBorder(cx, cy, CW, CH, 0xFFE8E8E8);
			g.drawCenteredTextWithShadow(textRenderer, "" + n, cx + CW / 2, cy + 4, 0xFFFFFFFF);
			chip(g, n, cx + CW / 2, cy + CH / 2);
		}
		for (int r = 0; r < 3; r++) {
			int cx = x + 12 * CW, cy = y + r * CH;
			g.fill(cx, cy, cx + 28, cy + CH, 0xFF254B2D); g.drawBorder(cx, cy, 28, CH, 0xFFE8E8E8);
			g.drawCenteredTextWithShadow(textRenderer, "2:1", cx + 14, cy + 4, 0xFFFFFFFF);
			chip(g, 800 + (2 - r), cx + 14, cy + CH / 2);
		}
		int dy = y + 3 * CH + 2;
		String[] dz = {"1–12", "13–24", "25–36"};
		for (int d = 0; d < 3; d++) {
			g.fill(x + d * 4 * CW, dy, x + (d + 1) * 4 * CW, dy + 14, 0xFF254B2D); g.drawBorder(x + d * 4 * CW, dy, 4 * CW, 14, 0xFFE8E8E8);
			g.drawCenteredTextWithShadow(textRenderer, dz[d], x + d * 4 * CW + 2 * CW, dy + 3, 0xFFFFFFFF);
			chip(g, 700 + d, x + d * 4 * CW + 2 * CW, dy + 7);
		}
		int ey = dy + 16;
		String[] ev = {"1–18", "gui.lastdiamond.roulette.even", "gui.lastdiamond.roulette.red", "gui.lastdiamond.roulette.black", "gui.lastdiamond.roulette.odd", "19–36"};
		int[] keys = {500, 300, 100, 200, 400, 600};
		int[] fills = {0xFF254B2D, 0xFF254B2D, 0xFFB01E28, 0xFF1A1A1A, 0xFF254B2D, 0xFF254B2D};
		for (int e = 0; e < 6; e++) {
			int ex = x + e * 2 * CW;
			g.fill(ex, ey, ex + 2 * CW, ey + 14, fills[e]); g.drawBorder(ex, ey, 2 * CW, 14, 0xFFE8E8E8);
			Text t = ev[e].startsWith("gui") ? Text.translatable(ev[e]) : Text.literal(ev[e]);
			g.drawCenteredTextWithShadow(textRenderer, t, ex + CW, ey + 3, 0xFFFFFFFF);
			chip(g, keys[e], ex + CW, ey + 7);
		}
		int total = 0; for (int v : bets.values()) total += v;
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.roulette.total", total), x0() + 100, y0() + H - 22, 0xFFFFD54A);
		betLabel(g, y0() + H - 27 - 14);
	}

	private void chip(DrawContext g, int key, int cx, int cy) {
		Integer v = bets.get(key);
		if (v == null) return;
		g.fill(cx - 7, cy - 4, cx + 7, cy + 5, 0xFFEBBE28);
		g.drawBorder(cx - 7, cy - 4, 14, 9, 0xFF7A5A00);
		g.drawCenteredTextWithShadow(textRenderer, "" + v, cx, cy - 3, 0xFF000000);
	}

	/** Колесо: 37 карманов в реальном порядке, шарик крутится против колеса и замедляется. */
	private void drawWheel(DrawContext g) {
		int cx = x0() + 70, cy = y0() + 68, n = GameLogic.WHEEL.length;
		g.fill(cx - 44, cy - 44, cx + 44, cy + 44, 0xFF3A2410);
		double t = animStart < 0 ? 0 : Math.min(now() - animStart, T);
		double rot = -t * 0.04;
		for (int i = 0; i < n; i++) {
			double a = rot + i * 2 * Math.PI / n - Math.PI / 2;
			int px = cx + (int) (Math.cos(a) * 34), py = cy + (int) (Math.sin(a) * 34);
			g.fill(px - 3, py - 3, px + 3, py + 3, colorOf(GameLogic.WHEEL[i]));
		}
		g.fill(cx - 16, cy - 16, cx + 16, cy + 16, 0xFF6B4A1E);
		g.fill(cx - 4, cy - 4, cx + 4, cy + 4, 0xFFEBBE28);
		if (animStart >= 0 || waiting) {
			double end = rot + resultIndex * 2 * Math.PI / n - Math.PI / 2;
			double k = waiting && animStart < 0 ? 0 : Math.min(1.0, t / T);
			double ball = waiting && animStart < 0 ? now() * 0.5 : end + (1 - (1 - (1 - k) * (1 - k))) * 0 + (1 - k * k) * 6 * Math.PI;
			double rad = 24 + (1 - k) * 8;
			int bx = cx + (int) (Math.cos(ball) * rad), by = cy + (int) (Math.sin(ball) * rad);
			g.fill(bx - 2, by - 2, bx + 2, by + 2, 0xFFFFFFFF);
		}
	}
}
