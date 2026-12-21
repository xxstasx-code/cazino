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

/** Общая основа экранов столов: панель, фишки, ставка, ожидание ответа сервера. */
public abstract class CasinoScreen extends Screen {
	public static CasinoScreen current;
	protected final BlockPos pos;
	protected final int W, H;
	protected int chips, time, waitTicks;
	protected boolean waiting;
	protected float partial;

	protected CasinoScreen(Text title, BlockPos pos, int w, int h) { super(title); this.pos = pos; this.W = w; this.H = h; }

	protected int x0() { return (width - W) / 2; }
	protected int y0() { return (height - H) / 2; }
	protected float now() { return time + partial; }

	@Override
	protected void init() {
		current = this;
		recount();
		if (client.player != null) Bets.clamp(client.player);
		build();
	}

	protected void recount() {
		chips = 0;
		if (client != null && client.player != null)
			for (ItemStack s : client.player.getInventory().main) if (s.isOf(ModItems.CHIP)) chips += s.getCount();
	}

	protected abstract void build();
	protected abstract void draw(DrawContext g, int mx, int my);
	public abstract void onResult(GameResultS2C r);

	protected void betControls(int y) {
		int x = x0();
		addDrawableChild(ButtonWidget.builder(Text.literal("−"), b -> { Bets.down(); Bets.clamp(client.player); }).dimensions(x + 10, y, 20, 18).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> Bets.up()).dimensions(x + 33, y, 20, 18).build());
		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.game.max"), b -> { Bets.max(chips); Bets.clamp(client.player); }).dimensions(x + 56, y, 34, 18).build());
	}

	protected void betLabel(DrawContext g, int y) {
		Text t = Bets.free(client.player) ? Text.translatable("gui.lastdiamond.game.bet_free") : Text.translatable("gui.lastdiamond.game.bet", Bets.cur());
		g.drawTextWithShadow(textRenderer, t, x0() + 96, y + 5, 0xFFFFD54A);
	}

	protected void send(int game, int action, int param) {
		if (waiting) return;
		waiting = true; waitTicks = 0;
		ClientPlayNetworking.send(new GameActionC2S(pos, game, Bets.cur(), action, param));
	}

	@Override public boolean shouldPause() { return false; }
	@Override public void removed() { if (current == this) current = null; }
	@Override public void tick() { time++; if (waiting && ++waitTicks > 80) waiting = false; }

	@Override
	public void renderBackground(DrawContext g, int mx, int my, float dt) {
		super.renderBackground(g, mx, my, dt);
		partial = dt;
		int x = x0(), y = y0();
		g.fill(x, y, x + W, y + H, 0xF0123A22);
		g.drawBorder(x, y, W, H, 0xFFEBBE28);
		g.drawBorder(x + 2, y + 2, W - 4, H - 4, 0xFFFF3DAA);
		g.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 7, 0xFFFFD54A);
		g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.game.chips", chips), x + 10, y + 18, 0xFFFFFFFF);
		draw(g, mx, my);
	}
}
