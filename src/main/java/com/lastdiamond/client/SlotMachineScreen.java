package com.lastdiamond.client;

import com.lastdiamond.Bets;
import com.lastdiamond.LastDiamond;
import com.lastdiamond.ModItems;
import com.lastdiamond.SlotStrips;
import com.lastdiamond.net.SpinC2S;
import com.lastdiamond.net.SpinResultS2C;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Игровой автомат: три барабана по 24 стопа, на окне видно 3 ряда, выплата по центральной линии. */
public class SlotMachineScreen extends Screen {
	static SlotMachineScreen current;
	private static final Identifier BG = LastDiamond.id("textures/gui/slot_machine.png");
	private static final Identifier[] SYM = new Identifier[6];
	static { for (int i = 0; i < 6; i++) SYM[i] = LastDiamond.id("textures/gui/symbol_" + i + ".png"); }
	private static final int W = 176, H = 176, ROW = 24;

	private final BlockPos pos;
	private final float[] reel = new float[3];
	private final int[] fin = new int[3];
	private int state = 0, t = 0, res = -2, pending, chips;
	private ButtonWidget btn;

	public SlotMachineScreen(BlockPos pos) { super(Text.translatable("gui.lastdiamond.slot.title")); this.pos = pos; }

	@Override
	protected void init() {
		current = this;
		if (client != null && client.player != null) Bets.clamp(client.player);
		chips = 0;
		if (client != null && client.player != null)
			for (ItemStack s : client.player.getInventory().main) if (s.isOf(ModItems.CHIP)) chips += s.getCount();
		int x = (width - W) / 2, y = (height - H) / 2;
		addDrawableChild(ButtonWidget.builder(Text.literal("−"), b -> { Bets.down(); Bets.clamp(client.player); }).dimensions(x + 10, y + 146, 30, 20).build());
		btn = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.slot.spin"), b -> spin()).dimensions(x + 44, y + 146, 88, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> Bets.up()).dimensions(x + 136, y + 146, 30, 20).build());
	}

	@Override public void removed() { if (current == this) current = null; }
	@Override public boolean shouldPause() { return false; }

	private void spin() {
		if (state != 0) return;
		if (!Bets.free(client.player) && chips < Math.max(Bets.cur(), Bets.minBet(client.player))) { res = -1; return; }
		state = 1; t = 0; res = -2; btn.active = false;
		ClientPlayNetworking.send(new SpinC2S(pos, Bets.cur()));
	}

	public void onResult(SpinResultS2C r) {
		chips = r.chips();
		if (r.msg() < 0) { state = 0; res = -1; btn.active = true; return; }
		fin[0] = r.a(); fin[1] = r.b(); fin[2] = r.c();
		pending = r.msg(); state = 2; t = 0;
	}

	@Override
	public void tick() {
		t++;
		if (state == 1) {
			for (int i = 0; i < 3; i++) reel[i] = (reel[i] + 1.6f) % SlotStrips.N;
			if (t > 80) { state = 0; btn.active = true; }
		} else if (state == 2) {
			for (int i = 0; i < 3; i++) reel[i] = t < 20 + i * 12 ? (reel[i] + 1.6f) % SlotStrips.N : fin[i];
			if (t >= 20 + 2 * 12 + 8) { state = 0; res = pending; btn.active = true; }
		}
	}

	@Override
	public void renderBackground(DrawContext g, int mx, int my, float d) {
		super.renderBackground(g, mx, my, d);
		int x = (width - W) / 2, y = (height - H) / 2;
		g.drawTexture(BG, x, y, W, H, 0, 0, W, H, W, H);
		for (int i = 0; i < 3; i++) {
			int wx = x + 16 + i * 52, wy = y + 26, cy = wy + 38;
			g.enableScissor(wx, wy, wx + 40, wy + 76);
			float p = state == 2 && t >= 20 + i * 12 ? fin[i] : reel[i];
			int base = (int) Math.floor(p);
			float frac = state == 0 ? 0 : p - base;
			for (int k = -2; k <= 2; k++) {
				int sym = SlotStrips.symbol(i, base + k);
				int iy = (int) (cy - 10 + (k - frac) * ROW);
				g.drawTexture(SYM[sym], wx + 10, iy, 20, 20, 0, 0, 16, 16, 16, 16);
			}
			g.disableScissor();
			g.fill(wx, cy - 12, wx + 40, cy - 11, 0xFFEBBE28);
			g.fill(wx, cy + 12, wx + 40, cy + 13, 0xFFEBBE28);
		}
		g.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 9, 0xFFFFD54A);
		Text bet = Bets.free(client.player) ? Text.translatable("gui.lastdiamond.game.bet_free") : Text.translatable("gui.lastdiamond.slot.chips", chips, Bets.cur());
		g.drawCenteredTextWithShadow(textRenderer, bet, width / 2, y + 110, 0xFFFFFFFF);
		Text m = state != 0 ? Text.translatable("gui.lastdiamond.slot.spinning")
			: res == -1 ? Text.translatable("gui.lastdiamond.slot.nochips")
			: res >= 0 ? Text.translatable("gui.lastdiamond.slot.res." + res) : Text.empty();
		g.drawCenteredTextWithShadow(textRenderer, m, width / 2, y + 124, res >= 3 ? 0xFF7CFF7C : 0xFFFFB0B0);
		g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.slot.paytable"), width / 2, y + 135, 0xFF909090);
	}
}
