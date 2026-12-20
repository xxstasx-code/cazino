package com.lastdiamond.client;

import com.lastdiamond.Bets;
import com.lastdiamond.GameLogic;
import com.lastdiamond.ModItems;
import com.lastdiamond.net.GameActionC2S;
import com.lastdiamond.net.GameResultS2C;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Экран плинко (0), блэкджека (1), рулетки (2) и кассы (3). */
public class GameScreen extends Screen {
	static GameScreen current;
	private static final Set<Integer> RED = Set.of(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36);
	private static final String[] SUITS = {"♥", "♦", "♣", "♠"};
	private static final String[] RANKS = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"};
	private static final int[] MULTS = {1, 8, 64};
	private static final int W = 240;

	private final int game;
	private final BlockPos pos;
	private final Random rnd = new Random();
	private int H, chips, status = -9, payout, anim = -1, waitTicks, num = 17, multIdx = 0, loanIdx = 0;
	private boolean waiting;
	private List<Integer> data = List.of();
	private ButtonWidget dealBtn, hitBtn, standBtn;

	public GameScreen(int game, BlockPos pos) {
		super(Text.translatable("gui.lastdiamond.game.title." + game));
		this.game = game; this.pos = pos;
		H = switch (game) { case 2 -> 206; case 3 -> 212; default -> 190; };
	}

	private int x0() { return (width - W) / 2; }
	private int y0() { return (height - H) / 2; }

	@Override
	protected void init() {
		current = this;
		chips = 0;
		if (client != null && client.player != null)
			for (ItemStack s : client.player.getInventory().main) if (s.isOf(ModItems.CHIP)) chips += s.getCount();
		if (client.player != null) Bets.clamp(client.player);
		int x = x0(), y = y0();
		if (game < 3) {
			addDrawableChild(ButtonWidget.builder(Text.literal("−"), b -> { Bets.down(); Bets.clamp(client.player); }).dimensions(x + 10, y + 118, 22, 18).build());
			addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> Bets.up()).dimensions(x + W - 70, y + 118, 22, 18).build());
			addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.game.max"), b -> { Bets.max(chips); Bets.clamp(client.player); }).dimensions(x + W - 44, y + 118, 34, 18).build());
		}
		switch (game) {
			case 0 -> addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.game.drop"), b -> act(0, 0))
				.dimensions(x + 60, y + 148, 120, 20).build());
			case 1 -> {
				dealBtn = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.game.deal"), b -> act(0, 0)).dimensions(x + 14, y + 148, 66, 20).build());
				hitBtn = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.game.hit"), b -> act(1, 0)).dimensions(x + 87, y + 148, 66, 20).build());
				standBtn = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.game.stand"), b -> act(2, 0)).dimensions(x + 160, y + 148, 66, 20).build());
				updateBJButtons();
				if (status == -9) ClientPlayNetworking.send(new GameActionC2S(pos, 1, Bets.cur(), 3, 0));
			}
			case 2 -> {
				String[] k = {"red", "black", "even", "odd"};
				for (int i = 0; i < 4; i++) {
					final int t = i;
					addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.roulette." + k[i]), b -> act(0, t)).dimensions(x + 10 + i * 56, y + 142, 54, 18).build());
				}
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.roulette.low"), b -> act(0, 5)).dimensions(x + 10, y + 162, 70, 18).build());
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.roulette.high"), b -> act(0, 6)).dimensions(x + 85, y + 162, 70, 18).build());
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.roulette.zero"), b -> act(0, 4)).dimensions(x + 160, y + 162, 70, 18).build());
				addDrawableChild(ButtonWidget.builder(Text.literal("−"), b -> num = (num + 36) % 37).dimensions(x + 40, y + 182, 22, 18).build());
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.roulette.number", num), b -> act(0, 100 + num)).dimensions(x + 66, y + 182, 108, 18).build());
				addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> num = (num + 1) % 37).dimensions(x + 178, y + 182, 22, 18).build());
			}
			case 3 -> {
				int m = MULTS[multIdx];
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.cash.buy_emerald", m, m * 10), b -> act(0, m)).dimensions(x + 10, y + 56, 106, 20).build());
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.cash.buy_gold", m, m * 5), b -> act(1, m)).dimensions(x + 124, y + 56, 106, 20).build());
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.cash.buy_diamond", m, m * 40), b -> act(2, m)).dimensions(x + 10, y + 78, 106, 20).build());
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.cash.sell", m * 20, m), b -> act(3, m)).dimensions(x + 124, y + 78, 106, 20).build());
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.cash.pack", m), b -> act(6, m)).dimensions(x + 10, y + 100, 106, 20).build());
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.cash.unpack", m), b -> act(7, m)).dimensions(x + 124, y + 100, 106, 20).build());
				int amount = com.lastdiamond.Loans.AMOUNTS[loanIdx];
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.cash.loan_amount", amount), b -> { loanIdx = (loanIdx + 1) % 4; clearAndInit(); }).dimensions(x + 10, y + 128, 106, 20).build());
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.cash.loan_take"), b -> act(4, amount)).dimensions(x + 124, y + 128, 50, 20).build());
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.cash.loan_repay"), b -> act(5, 0)).dimensions(x + 178, y + 128, 52, 20).build());
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.cash.mult", m), b -> { multIdx = (multIdx + 1) % 3; clearAndInit(); }).dimensions(x + 60, y + 160, 120, 20).build());
			}
		}
	}

	private void act(int action, int param) {
		if (waiting) return;
		if (game == 0 || game == 2) { anim = -1; data = List.of(); status = -9; }
		waiting = true; waitTicks = 0;
		ClientPlayNetworking.send(new GameActionC2S(pos, game, Bets.cur(), action, param));
	}

	public void onResult(GameResultS2C r) {
		if (r.game() != game) return;
		waiting = false;
		chips = r.chips(); status = r.status(); payout = r.payout(); data = r.data();
		anim = (game == 0 || game == 2) && status == 0 ? 0 : -1;
		if (game == 1) updateBJButtons();
	}

	private boolean bjActive() { return game == 1 && status == 0; }

	private void updateBJButtons() {
		if (dealBtn == null) return;
		dealBtn.active = !bjActive(); hitBtn.active = bjActive(); standBtn.active = bjActive();
	}

	@Override public boolean shouldPause() { return false; }
	@Override public void removed() { if (current == this) current = null; }

	@Override
	public void tick() {
		if (waiting && ++waitTicks > 80) waiting = false;
		if (anim >= 0) anim++;
	}

	// ---------------- отрисовка ----------------
	@Override
	public void renderBackground(DrawContext g, int mx, int my, float d) {
		super.renderBackground(g, mx, my, d);
		int x = x0(), y = y0();
		g.fill(x, y, x + W, y + H, 0xF0150A25);
		g.drawBorder(x, y, W, H, 0xFFFF3DAA);
		g.drawBorder(x + 2, y + 2, W - 4, H - 4, 0xFFEBBE28);
		g.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 8, 0xFFFFD54A);
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.chips", chips), x + 10, y + 20, 0xFFFFFFFF);
		if (game < 3) g.drawCenteredTextWithShadow(textRenderer, Bets.free(client.player) ? Text.translatable("gui.lastdiamond.game.bet_free") : Text.translatable("gui.lastdiamond.game.bet", Bets.cur()), x + W / 2 - 14, y + 123, 0xFFFFD54A);
		switch (game) {
			case 0 -> drawPlinko(g, x, y);
			case 1 -> drawBlackjack(g, x, y);
			case 2 -> drawRoulette(g, x, y);
			case 3 -> {
				g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.cash.rates"), width / 2, y + 32, 0xFFB0B0B0);
				if (ClientState.debt > 0)
					g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.cash.debt", ClientState.debt, ClientState.daysLeft), width / 2, y + 44, 0xFFFF5050);
				g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.cash.loan_info"), width / 2, y + 152 - 0, 0xFF808080);
				if (status == 0) g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.cash.ok"), width / 2, y + 190, 0xFF7CFF7C);
				if (status == 1) g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.cash.fail"), width / 2, y + 190, 0xFFFFB0B0);
			}
		}
		if (status == -1) g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.nochips"), width / 2, y + 104, 0xFFFFB0B0);
	}

	private void drawPlinko(DrawContext g, int x, int y) {
		int cx = x + W / 2, top = y + 34, dx = 20;
		for (int r = 0; r < 8; r++)
			for (int j = 0; j <= r + 1; j++) {
				int px = cx + (2 * j - (r + 1)) * dx / 2, py = top + r * 8;
				g.fill(px - 1, py - 1, px + 1, py + 1, 0xFFCCCCCC);
			}
		for (int k = 0; k < 9; k++) {
			int bx = cx + (2 * k - 8) * dx / 2 - dx / 2 + 1, by = top + 66, m = GameLogic.PLINKO[k];
			int col = m >= 30 ? 0xFFD4A017 : m >= 10 ? 0xFF2E8B57 : 0xFF8B2E2E;
			g.fill(bx, by, bx + dx - 2, by + 14, col);
			String t = m % 10 == 0 ? "" + m / 10 : String.format("%.1f", m / 10f);
			g.drawCenteredTextWithShadow(textRenderer, t, bx + (dx - 2) / 2, by + 3, 0xFFFFFFFF);
		}
		boolean done = true;
		if (anim >= 0 && data.size() >= 9) {
			int step = Math.min(anim / 5, 8);
			float f = step < 8 ? (anim % 5) / 5f : 0;
			float bx = ballX(step, cx, dx), by = top + step * 8 - 6;
			if (step < 8) { bx += (ballX(step + 1, cx, dx) - bx) * f; by += 8 * f; }
			g.fill((int) bx - 2, (int) by - 2, (int) bx + 3, (int) by + 3, 0xFFFFD54A);
			done = anim >= 8 * 5 + 6;
		}
		if (status == 0 && done) {
			boolean win = payout > 0;
			g.drawCenteredTextWithShadow(textRenderer, win ? Text.translatable("gui.lastdiamond.game.win", payout) : Text.translatable("gui.lastdiamond.game.lose"),
				width / 2, y + 104, win ? 0xFF7CFF7C : 0xFFFFB0B0);
		}
	}

	private float ballX(int step, int cx, int dx) {
		int k = 0;
		for (int i = 0; i < step; i++) k += data.get(i);
		return cx + (2 * k - step) * dx / 2f;
	}

	private void drawRoulette(DrawContext g, int x, int y) {
		boolean spinning = anim >= 0 && anim < 30 || waiting;
		int n = spinning || data.isEmpty() ? (data.isEmpty() && !spinning ? 0 : rnd.nextInt(37)) : data.get(0);
		int col = n == 0 ? 0xFF1E7B3A : RED.contains(n) ? 0xFFB01E28 : 0xFF202020;
		int cx = x + W / 2;
		g.fill(cx - 36, y + 34, cx + 36, y + 90, col);
		g.drawBorder(cx - 36, y + 34, 72, 56, 0xFFEBBE28);
		g.getMatrices().push();
		g.getMatrices().scale(3f, 3f, 1f);
		g.drawCenteredTextWithShadow(textRenderer, "" + n, cx / 3, (y + 52) / 3, 0xFFFFFFFF);
		g.getMatrices().pop();
		if (status == 0 && !spinning && !data.isEmpty()) {
			Text c = Text.translatable("gui.lastdiamond.roulette.color." + (n == 0 ? 2 : RED.contains(n) ? 0 : 1));
			g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.roulette.result", n, c), cx, y + 94, 0xFFFFFFFF);
			boolean win = payout > 0;
			g.drawCenteredTextWithShadow(textRenderer, win ? Text.translatable("gui.lastdiamond.game.win", payout) : Text.translatable("gui.lastdiamond.game.lose"),
				cx, y + 104, win ? 0xFF7CFF7C : 0xFFFFB0B0);
		}
	}

	private void drawBlackjack(DrawContext g, int x, int y) {
		if (data.size() < 2 || status < 0) return;
		int n = data.get(0);
		List<Integer> pl = new ArrayList<>(data.subList(1, 1 + n));
		int m = data.get(1 + n);
		List<Integer> de = new ArrayList<>(data.subList(2 + n, 2 + n + m));
		drawHand(g, de, x + 14, y + 34, status == 0);
		drawHand(g, pl, x + 14, y + 72, false);
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.dealer", status == 0 ? "?" : "" + GameLogic.total(de)), x + 14, y + 28 - 0, 0xFFB0B0B0);
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.you", GameLogic.total(pl)), x + 14, y + 64, 0xFFB0B0B0);
		if (status > 0) g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.bj." + status, payout), width / 2, y + 104, status == 2 ? 0xFFFFB0B0 : 0xFF7CFF7C);
		else g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.bj.0"), width / 2, y + 104, 0xFFFFD54A);
	}

	private void drawHand(DrawContext g, List<Integer> hand, int x, int y, boolean hideSecond) {
		for (int i = 0; i < hand.size(); i++) drawCard(g, hand.get(i), x + 80 + i * 26, y - 4, false);
		if (hideSecond) drawCard(g, 0, x + 80 + hand.size() * 26, y - 4, true);
	}

	private void drawCard(DrawContext g, int c, int x, int y, boolean back) {
		g.fill(x, y, x + 22, y + 30, back ? 0xFF2A4FA0 : 0xFFF5F5F0);
		g.drawBorder(x, y, 22, 30, 0xFF000000);
		if (back) return;
		int col = c / 13 < 2 ? 0xFFC81E28 : 0xFF141414;
		g.drawText(textRenderer, RANKS[c % 13], x + 3, y + 3, col, false);
		g.drawText(textRenderer, SUITS[c / 13], x + 3, y + 16, col, false);
	}
}
