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

/** Блэкджек: 6 колод, дилер стоит на 17, блэкджек 3:2, удвоение, сплит пары. */
public class BlackjackScreen extends CasinoScreen {
	private final CardArt anim = new CardArt();
	private int status = -9, payout, active;
	private final List<List<Integer>> hands = new ArrayList<>();
	private final List<int[]> meta = new ArrayList<>(); // {результат, удвоена}
	private List<Integer> dealer = new ArrayList<>();
	private ButtonWidget deal, hit, stand, dbl, split;

	public BlackjackScreen(BlockPos pos) { super(Text.translatable("gui.lastdiamond.game.title.1"), pos, 300, 232); }

	@Override
	protected void build() {
		int y = y0() + H - 52, x = x0();
		deal = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.game.deal"), b -> { anim.reset(); send(1, 0, 0); }).dimensions(x + 8, y, 54, 20).build());
		hit = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.game.hit"), b -> send(1, 1, 0)).dimensions(x + 66, y, 54, 20).build());
		stand = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.game.stand"), b -> send(1, 2, 0)).dimensions(x + 124, y, 54, 20).build());
		dbl = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.bj.double"), b -> send(1, 4, 0)).dimensions(x + 182, y, 54, 20).build());
		split = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.bj.split"), b -> send(1, 5, 0)).dimensions(x + 240, y, 52, 20).build());
		betControls(y0() + H - 26);
		refresh();
		send(1, 3, 0);
	}

	private boolean playing() { return status == 0; }

	private void refresh() {
		if (deal == null) return;
		deal.active = !playing() && !waiting;
		hit.active = stand.active = playing() && !waiting;
		List<Integer> h = playing() && active < hands.size() ? hands.get(active) : null;
		dbl.active = h != null && h.size() == 2 && !waiting && chips >= Bets.cur();
		split.active = h != null && hands.size() == 1 && h.size() == 2 && GameLogic.value(h.get(0)) == GameLogic.value(h.get(1)) && !waiting && chips >= Bets.cur();
	}

	@Override
	public void onResult(GameResultS2C r) {
		waiting = false; chips = r.chips(); status = r.status(); payout = r.payout();
		hands.clear(); meta.clear(); dealer = new ArrayList<>(); active = 0;
		if (status == 0 || status == 1) {
			List<Integer> d = r.data(); int i = 0;
			active = d.get(i++); int n = d.get(i++);
			for (int h = 0; h < n; h++) {
				int res = d.get(i++), dbl = d.get(i++), nc = d.get(i++);
				List<Integer> cs = new ArrayList<>();
				for (int c = 0; c < nc; c++) cs.add(d.get(i++));
				hands.add(cs); meta.add(new int[]{res, dbl});
			}
			int dn = d.get(i++);
			for (int c = 0; c < dn; c++) dealer.add(d.get(i++));
		}
		refresh();
	}

	@Override
	public void tick() { super.tick(); refresh(); }

	@Override
	protected void draw(DrawContext g, int mx, int my) {
		int x = x0(), y = y0(), deckX = x + W - 44, deckY = y + 26;
		CardArt.drawCard(g, textRenderer, -1, deckX, deckY, 30, 42, 0f, false);
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.dealer", playing() ? "?" : dealer.isEmpty() ? "" : "" + GameLogic.total(dealer)), x + 10, y + 30, 0xFFB0B0B0);
		for (int i = 0; i < dealer.size(); i++) anim.draw(g, textRenderer, 100 + i, dealer.get(i), x + 10 + i * 34, y + 42, 30, 42, deckX, deckY, now(), false);
		if (playing() && dealer.size() == 1) CardArt.drawCard(g, textRenderer, -1, x + 10 + 34, y + 42, 30, 42, 0f, false);
		int hw = hands.size() > 1 ? 140 : 280;
		for (int h = 0; h < hands.size(); h++) {
			int hx = x + 10 + h * 150, hy = y + 104;
			List<Integer> cs = hands.get(h);
			boolean act = playing() && h == active && hands.size() > 1;
			g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.you", GameLogic.total(cs)).copy().append(meta.get(h)[1] == 1 ? Text.literal(" ×2") : Text.empty()), hx, hy - 12, act ? 0xFFFFD54A : 0xFFB0B0B0);
			for (int i = 0; i < cs.size(); i++) anim.draw(g, textRenderer, h * 20 + i, cs.get(i), hx + Math.min(i * 30, hw - 30), hy, 30, 42, deckX, deckY, now(), false);
			if (status == 1) {
				int res = meta.get(h)[0];
				g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.bj.res." + res), hx, hy + 46, res == 2 ? 0xFFFFB0B0 : res == 3 ? 0xFFFFD54A : 0xFF7CFF7C);
			}
		}
		int my2 = y + H - 66;
		if (status == -1) g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.nochips"), width / 2, my2, 0xFFFFB0B0);
		else if (status == 1) g.drawCenteredTextWithShadow(textRenderer, payout > 0 ? Text.translatable("gui.lastdiamond.game.win", payout) : Text.translatable("gui.lastdiamond.game.lose"), width / 2, my2, payout > 0 ? 0xFF7CFF7C : 0xFFFFB0B0);
		else if (status == 0) g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.bj.0"), width / 2, my2, 0xFFFFD54A);
		else g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.bj.rules"), width / 2, my2, 0xFFB0B0B0);
		betLabel(g, y0() + H - 26);
	}
}
