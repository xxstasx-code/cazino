package com.lastdiamond.client;

import com.lastdiamond.Bets;
import com.lastdiamond.GameLogic;
import com.lastdiamond.net.GameResultS2C;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Плинко: выбираешь слот сброса (▼), шарик падает через 12 рядов колышков в одну из 9 корзин. */
public class PlinkoScreen extends CasinoScreen {
	private static final int CELL = 12, ROWS = GameLogic.PLINKO_ROWS, TICKS = 5;
	private List<Integer> data = new ArrayList<>();
	private float animStart = -1;
	private int status = -9, payout;
	private final List<ButtonWidget> drops = new ArrayList<>();

	public PlinkoScreen(BlockPos pos) { super(Text.translatable("gui.lastdiamond.game.title.0"), pos, 260, 250); }

	private int bx0() { return x0() + (W - 18 * CELL) / 2; }

	@Override
	protected void build() {
		drops.clear();
		for (int c = 0; c < 9; c++) {
			final int col = c;
			drops.add(addDrawableChild(ButtonWidget.builder(Text.literal("▼"), b -> { if (!busy()) { data = new ArrayList<>(); status = -9; animStart = -1; send(0, 0, col); } })
				.dimensions(bx0() + (2 * c + 1) * CELL - 10, y0() + 28, 20, 14).build()));
		}
		betControls(y0() + H - 26);
	}

	private boolean busy() { return waiting || (animStart >= 0 && now() - animStart < ROWS * TICKS + 12); }

	@Override
	public void onResult(GameResultS2C r) {
		waiting = false; chips = r.chips(); status = r.status(); payout = r.payout();
		if (r.status() == 0 && r.data().size() >= ROWS + 2) { data = new ArrayList<>(r.data()); animStart = now(); }
	}

	@Override
	protected void draw(DrawContext g, int mx, int my) {
		int x = bx0(), top = y0() + 52;
		for (ButtonWidget b : drops) b.active = !busy();
		for (int r = 0; r < ROWS; r++)
			for (int hx = (r % 2 == 0 ? 1 : 2); hx <= 17; hx += 2) g.fill(x + hx * CELL - 1, top + r * CELL - 1, x + hx * CELL + 1, top + r * CELL + 1, 0xFFD8D8D8);
		g.fill(x, top - 4, x + 1, top + ROWS * CELL + 4, 0xFF888888);
		g.fill(x + 18 * CELL - 1, top - 4, x + 18 * CELL, top + ROWS * CELL + 4, 0xFF888888);
		boolean done = animStart >= 0 && now() - animStart >= ROWS * TICKS + 6;
		int win = done && data.size() > ROWS + 1 ? data.get(ROWS + 1) : -1;
		for (int k = 0; k < 9; k++) {
			int m = GameLogic.PLINKO[k], bxk = x + k * 2 * CELL, by = top + ROWS * CELL + 6;
			int col = m >= 30 ? 0xFFD4A017 : m >= 10 ? 0xFF2E8B57 : m > 0 ? 0xFF3A5FA0 : 0xFF8B2E2E;
			g.fill(bxk + 1, by, bxk + 2 * CELL - 1, by + 16, col);
			if (k == win) g.drawBorder(bxk, by - 1, 2 * CELL, 18, 0xFFFFFFFF);
			String t = m == 0 ? "0" : m % 10 == 0 ? "×" + m / 10 : "×" + String.format("%.1f", m / 10f);
			g.drawCenteredTextWithShadow(textRenderer, t, bxk + CELL, by + 4, 0xFFFFFFFF);
		}
		if (animStart >= 0 && data.size() > ROWS) {
			float t = now() - animStart, s = Math.min(ROWS, t / TICKS);
			int i = (int) s; float f = s - i;
			float hx = data.get(i) + (i < ROWS ? (data.get(i + 1) - data.get(i)) * f : 0);
			float hop = i < ROWS ? (float) -Math.abs(Math.sin(f * Math.PI)) * 5f : 0f;
			int bxp = (int) (x + hx * CELL), byp = (int) (top + s * CELL + hop - 2);
			g.fill(bxp - 3, byp - 3, bxp + 3, byp + 3, 0xFFFFD54A);
			g.drawBorder(bxp - 3, byp - 3, 6, 6, 0xFF7A5A00);
		}
		int ty = y0() + H - 46;
		if (status == -1) g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.nochips"), width / 2, ty, 0xFFFFB0B0);
		else if (done) g.drawCenteredTextWithShadow(textRenderer, payout > 0 ? Text.translatable("gui.lastdiamond.game.win", payout) : Text.translatable("gui.lastdiamond.game.lose"), width / 2, ty, payout > 0 ? 0xFF7CFF7C : 0xFFFFB0B0);
		else if (animStart < 0) g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.plinko.hint"), width / 2, ty, 0xFFB0B0B0);
		betLabel(g, y0() + H - 26);
	}
}
