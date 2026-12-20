package com.lastdiamond.client;

import com.lastdiamond.Bets;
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

import java.util.List;

/** Покер против дилера. Клик по своей карте — пометить на обмен. */
public class PokerScreen extends Screen {
	static PokerScreen current;
	private static final String[] SUITS = {"♥", "♦", "♣", "♠"};
	private static final String[] RANKS = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"};
	private static final int W = 260, H = 200;

	private final BlockPos pos;
	private int phase = 0, chips, payout, mask, waitTicks;
	private boolean waiting;
	private List<Integer> d = List.of();
	private ButtonWidget join, dealNow, exchange;

	public PokerScreen(BlockPos pos) { super(Text.translatable("gui.lastdiamond.game.title.4")); this.pos = pos; }

	private int x0() { return (width - W) / 2; }
	private int y0() { return (height - H) / 2; }
	private int dv(int i) { return d.size() > i ? d.get(i) : -1; }
	private int seated() { return dv(2); }

	@Override
	protected void init() {
		current = this;
		chips = 0;
		if (client.player != null) {
			for (ItemStack s : client.player.getInventory().main) if (s.isOf(ModItems.CHIP)) chips += s.getCount();
			Bets.clamp(client.player);
		}
		int x = x0(), y = y0();
		addDrawableChild(ButtonWidget.builder(Text.literal("−"), b -> { Bets.down(); Bets.clamp(client.player); }).dimensions(x + 10, y + 150, 22, 18).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> Bets.up()).dimensions(x + 120, y + 150, 22, 18).build());
		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.game.max"), b -> { Bets.max(chips); Bets.clamp(client.player); }).dimensions(x + 146, y + 150, 34, 18).build());
		join = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.poker.join"), b -> act(0, 0)).dimensions(x + 10, y + 174, 76, 20).build());
		dealNow = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.poker.deal"), b -> act(1, 0)).dimensions(x + 92, y + 174, 76, 20).build());
		exchange = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.poker.exchange"), b -> act(3, mask)).dimensions(x + 174, y + 174, 76, 20).build());
		refresh();
		ClientPlayNetworking.send(new GameActionC2S(pos, 4, Bets.cur(), 5, 0));
	}

	private void refresh() {
		if (join == null) return;
		join.active = phase == 0 && seated() == 0;
		dealNow.active = phase == 0 && seated() > 0;
		exchange.active = phase == 1 && seated() == 1;
	}

	private void act(int action, int param) {
		if (waiting) return;
		waiting = true; waitTicks = 0;
		ClientPlayNetworking.send(new GameActionC2S(pos, 4, Bets.cur(), action, param));
	}

	public void onResult(GameResultS2C r) {
		waiting = false;
		chips = r.chips(); payout = r.payout();
		if (r.status() == -1) { phase = 0; d = List.of(); }
		else { phase = r.status(); d = r.data(); }
		if (phase != 1) mask = 0;
		refresh();
	}

	@Override public boolean shouldPause() { return false; }
	@Override public void removed() { if (current == this) current = null; }
	@Override public void tick() { if (waiting && ++waitTicks > 60) waiting = false; }

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (phase == 1 && seated() == 1) {
			int x = x0() + 20, y = y0() + 88;
			for (int i = 0; i < 5; i++) {
				int cx = x + i * 46;
				if (mx >= cx && mx < cx + 32 && my >= y && my < y + 44) { mask ^= 1 << i; return true; }
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public void renderBackground(DrawContext g, int mx, int my, float dt) {
		super.renderBackground(g, mx, my, dt);
		int x = x0(), y = y0();
		g.fill(x, y, x + W, y + H, 0xF0123A22);
		g.drawBorder(x, y, W, H, 0xFFEBBE28);
		g.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 8, 0xFFFFD54A);
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.chips", chips), x + 10, y + 20, 0xFFFFFFFF);
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.poker.players", dv(1)), x + W - 90, y + 20, 0xFFB0B0B0);
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.poker.dealer"), x + 10, y + 30, 0xFFB0B0B0);
		for (int i = 0; i < 5; i++) drawCard(g, dv(11 + i), x + 20 + i * 46, y + 40, phase >= 1, false);
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.poker.you"), x + 10, y + 82 - 0, 0xFFB0B0B0);
		for (int i = 0; i < 5; i++) drawCard(g, dv(6 + i), x + 20 + i * 46, y + 88, phase >= 1 && seated() > 0, (mask >> i & 1) == 1);
		if (dv(5) >= 0) g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.poker.rank." + dv(5)), x + 150, y + 30, 0xFFFFB0B0);
		if (dv(4) >= 0) g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.poker.rank." + dv(4)), x + 150, y + 82, 0xFF7CFF7C);
		Text msg = switch (dv(3)) {
			case 1 -> Text.translatable("gui.lastdiamond.game.win", payout);
			case 2 -> Text.translatable("gui.lastdiamond.game.lose");
			case 3 -> Text.translatable("gui.lastdiamond.game.bj.3");
			default -> phase == 0 ? (dv(1) > 0 ? Text.translatable("gui.lastdiamond.poker.wait", dv(0)) : Text.translatable("gui.lastdiamond.poker.sit"))
				: phase == 1 ? Text.translatable("gui.lastdiamond.poker.draw", dv(0)) : Text.empty();
		};
		g.drawCenteredTextWithShadow(textRenderer, msg, width / 2, y + 136, dv(3) == 1 ? 0xFF7CFF7C : dv(3) == 2 ? 0xFFFFB0B0 : 0xFFFFD54A);
		Text bet = Bets.free(client.player) ? Text.translatable("gui.lastdiamond.game.bet_free") : Text.translatable("gui.lastdiamond.game.bet", Bets.cur());
		g.drawCenteredTextWithShadow(textRenderer, bet, x + 76, y + 155, 0xFFFFD54A);
	}

	private void drawCard(DrawContext g, int c, int x, int y, boolean dealt, boolean marked) {
		boolean back = c < 0;
		if (!dealt && back) { g.drawBorder(x, y, 32, 44, 0x60FFFFFF); return; }
		int top = marked ? y - 6 : y;
		g.fill(x, top, x + 32, top + 44, back ? 0xFF2A4FA0 : 0xFFF5F5F0);
		g.drawBorder(x, top, 32, 44, marked ? 0xFFFFD54A : 0xFF000000);
		if (back) return;
		int col = c / 13 < 2 ? 0xFFC81E28 : 0xFF141414;
		g.drawText(textRenderer, RANKS[c % 13], x + 4, top + 4, col, false);
		g.drawText(textRenderer, SUITS[c / 13], x + 4, top + 22, col, false);
	}
}
