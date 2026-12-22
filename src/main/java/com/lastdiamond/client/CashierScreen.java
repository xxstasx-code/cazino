package com.lastdiamond.client;

import com.lastdiamond.Loans;
import com.lastdiamond.net.GameResultS2C;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** Касса: обмен изумрудов, золота и алмазов на доллары, патроны для фишкомёта, кредит под 79.8% в день. */
public class CashierScreen extends CasinoScreen {
	private static final int[] MULTS = {1, 8, 64};
	private int status = -9, multIdx = 0, loanIdx = 0;

	public CashierScreen(BlockPos pos) { super(Text.translatable("gui.lastdiamond.game.title.3"), pos, 240, 200); }

	@Override
	protected void build() {
		int x = x0(), y = y0(), m = MULTS[multIdx];
		btn(x + 10, y + 50, 106, Text.translatable("gui.lastdiamond.cash.buy_emerald", m, m * 100), 0, m);
		btn(x + 124, y + 50, 106, Text.translatable("gui.lastdiamond.cash.buy_gold", m, m * 50), 1, m);
		btn(x + 10, y + 72, 106, Text.translatable("gui.lastdiamond.cash.buy_diamond", m, m * 400), 2, m);
		btn(x + 124, y + 72, 106, Text.translatable("gui.lastdiamond.cash.ammo", m * 10, m * 50), 6, m);
		int amount = Loans.AMOUNTS[loanIdx];
		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.cash.loan_amount", amount), b -> { loanIdx = (loanIdx + 1) % 4; clearAndInit(); }).dimensions(x + 10, y + 108, 106, 20).build());
		btn(x + 124, y + 108, 50, Text.translatable("gui.lastdiamond.cash.loan_take"), 4, amount);
		btn(x + 178, y + 108, 52, Text.translatable("gui.lastdiamond.cash.loan_repay"), 5, 0);
		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.cash.mult", m), b -> { multIdx = (multIdx + 1) % 3; clearAndInit(); }).dimensions(x + 60, y + 150, 120, 20).build());
	}

	private void btn(int x, int y, int w, Text t, int action, int param) {
		addDrawableChild(ButtonWidget.builder(t, b -> send(3, action, param)).dimensions(x, y, w, 20).build());
	}

	@Override public void onResult(GameResultS2C r) { waiting = false; status = r.status(); }
	@Override public void tick() { super.tick(); chips = ClientState.balance; }

	@Override
	protected void draw(DrawContext g, int mx, int my) {
		int y = y0();
		g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.cash.rates"), width / 2, y + 32, 0xFFB0B0B0);
		if (ClientState.debt > 0) g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.cash.debt", ClientState.debt, ClientState.daysLeft), width / 2, y + 40, 0xFFFF5050);
		g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.cash.loan_info"), width / 2, y + 134, 0xFF808080);
		if (status == 0) g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.cash.ok"), width / 2, y + 178, 0xFF7CFF7C);
		if (status == 1) g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.cash.fail"), width / 2, y + 178, 0xFFFFB0B0);
	}
}
