package com.lastdiamond.client;

import com.lastdiamond.Bets;
import com.lastdiamond.net.GameResultS2C;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/**
 * Casino Hold'em против дилера. Анте → флоп → Колл (2×) или Фолд → тёрн и ривер → вскрытие.
 * Данные: [таймер, игроков, место, результат, ранг мой, ранг дилера, квалификация, 2 моих, 5 общих, 2 дилера].
 */
public class PokerScreen extends CasinoScreen {
	private final CardArt anim = new CardArt();
	private int phase = 0, payout;
	private List<Integer> d = List.of();
	private ButtonWidget ante, deal, call, fold;

	public PokerScreen(BlockPos pos) { super(Text.translatable("gui.lastdiamond.game.title.4"), pos, 290, 226); }

	private int dv(int i) { return d.size() > i ? d.get(i) : -1; }

	@Override
	protected void build() {
		int x = x0(), y = y0() + H - 52;
		ante = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.poker.join"), b -> send(4, 0, 0)).dimensions(x + 8, y, 64, 20).build());
		deal = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.poker.deal"), b -> send(4, 1, 0)).dimensions(x + 76, y, 64, 20).build());
		call = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.poker.call"), b -> send(4, 3, 0)).dimensions(x + 144, y, 80, 20).build());
		fold = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.poker.fold"), b -> send(4, 4, 0)).dimensions(x + 228, y, 54, 20).build());
		betControls(y0() + H - 26);
		refresh();
		send(4, 5, 0);
	}

	private void refresh() {
		if (ante == null) return;
		ante.active = phase == 0 && dv(2) == 0;
		deal.active = phase == 0 && dv(2) > 0;
		call.active = fold.active = phase == 1 && dv(2) == 1;
	}

	@Override
	public void onResult(GameResultS2C r) {
		waiting = false; chips = r.chips(); payout = r.payout();
		if (r.status() == -1) { phase = 0; d = List.of(); }
		else { if (r.status() == 0 && phase != 0) anim.reset(); phase = r.status(); d = r.data(); }
		if (phase == 0) anim.reset();
		refresh();
	}

	@Override public void tick() { super.tick(); refresh(); }

	@Override
	protected void draw(DrawContext g, int mx, int my) {
		int x = x0(), y = y0(), deckX = x + W - 40, deckY = y + 22;
		CardArt.drawCard(g, textRenderer, -1, deckX, deckY, 30, 42, 0f, false);
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.poker.players", dv(1)), x + W - 100, y + 18, 0xFFB0B0B0);
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.poker.dealer"), x + 10, y + 30, 0xFFB0B0B0);
		for (int i = 0; i < 2; i++) { int c = dv(14 + i); if (phase >= 1 && c < 0) CardArt.drawCard(g, textRenderer, -1, x + 10 + i * 34, y + 42, 30, 42, 0f, false); else anim.draw(g, textRenderer, 50 + i, c, x + 10 + i * 34, y + 42, 30, 42, deckX, deckY, now(), false); }
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.poker.board"), x + 10, y + 92, 0xFFB0B0B0);
		for (int i = 0; i < 5; i++) { int c = dv(9 + i); if (phase >= 1 && c < 0) CardArt.drawCard(g, textRenderer, -1, x + 10 + i * 34, y + 104, 30, 42, 0f, false); else anim.draw(g, textRenderer, 60 + i, c, x + 10 + i * 34, y + 104, 30, 42, deckX, deckY, now(), false); }
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.poker.you"), x + 190, y + 92, 0xFFB0B0B0);
		for (int i = 0; i < 2; i++) anim.draw(g, textRenderer, 70 + i, dv(7 + i), x + 190 + i * 34, y + 104, 30, 42, deckX, deckY, now(), false);
		if (dv(5) >= 0) g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.poker.rank." + dv(5)), x + 80, y + 30, dv(6) == 1 ? 0xFFFFB0B0 : 0xFFFFD54A);
		if (dv(4) >= 0) g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.poker.rank." + dv(4)), x + 230 - 40, y + 150, 0xFF7CFF7C);
		Text msg = switch (dv(3)) {
			case 1 -> Text.translatable(dv(6) == 0 ? "gui.lastdiamond.poker.noqual" : "gui.lastdiamond.game.win", payout);
			case 2 -> Text.translatable("gui.lastdiamond.game.lose");
			case 3 -> Text.translatable("gui.lastdiamond.game.bj.3");
			case 4 -> Text.translatable("gui.lastdiamond.poker.folded");
			default -> phase == 0 ? (dv(1) > 0 ? Text.translatable("gui.lastdiamond.poker.wait", dv(0)) : Text.translatable("gui.lastdiamond.poker.sit"))
				: phase == 1 ? Text.translatable("gui.lastdiamond.poker.decide", dv(0)) : Text.empty();
		};
		g.drawCenteredTextWithShadow(textRenderer, msg, width / 2, y + H - 68, dv(3) == 1 ? 0xFF7CFF7C : dv(3) == 2 ? 0xFFFFB0B0 : 0xFFFFD54A);
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.poker.rules"), x + 10, y + 158, 0xFF909090);
		betLabel(g, y0() + H - 26);
	}
}
