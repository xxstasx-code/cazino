package com.lastdiamond.client;

import com.lastdiamond.Bets;
import com.lastdiamond.LastDiamond;
import com.lastdiamond.ModItems;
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

import java.util.Random;

public class SlotMachineScreen extends Screen {
	static SlotMachineScreen current;
	private static final Identifier BG = LastDiamond.id("textures/gui/slot_machine.png");
	private static final Identifier[] SYM = new Identifier[6];
	static { for (int i = 0; i < 6; i++) SYM[i] = LastDiamond.id("textures/gui/symbol_" + i + ".png"); }
	private static final int W = 176, H = 136;

	private final BlockPos pos;
	private final int[] shown = new int[3], fin = new int[3];
	private final Random rnd = new Random();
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
		addDrawableChild(ButtonWidget.builder(Text.literal("−"), b -> { Bets.down(); Bets.clamp(client.player); }).dimensions(x + 10, y + 106, 30, 20).build());
		btn = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.slot.spin"), b -> spin())
			.dimensions(x + 44, y + 106, 88, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> Bets.up()).dimensions(x + 136, y + 106, 30, 20).build());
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
			for (int i = 0; i < 3; i++) shown[i] = rnd.nextInt(6);
			if (t > 80) { state = 0; btn.active = true; }
		} else if (state == 2) {
			for (int i = 0; i < 3; i++) shown[i] = t < 20 + i * 12 ? rnd.nextInt(6) : fin[i];
			if (t >= 20 + 2 * 12 + 8) { state = 0; res = pending; btn.active = true; }
		}
	}

	@Override
	public void renderBackground(DrawContext g, int mx, int my, float d) {
		super.renderBackground(g, mx, my, d);
		int x = (width - W) / 2, y = (height - H) / 2;
		g.drawTexture(BG, x, y, W, H, 0, 0, W, H, W, H);
		for (int i = 0; i < 3; i++)
			g.drawTexture(SYM[shown[i]], x + 20 + i * 52, y + 34, 32, 32, 0, 0, 16, 16, 16, 16);
		g.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 12, 0xFFFFD54A);
		g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.slot.chips", chips, Bets.cur()), width / 2, y + 74, 0xFFFFFFFF);
		Text m = state != 0 ? Text.translatable("gui.lastdiamond.slot.spinning")
			: res == -1 ? Text.translatable("gui.lastdiamond.slot.nochips")
			: res >= 0 ? Text.translatable("gui.lastdiamond.slot.res." + res) : Text.empty();
		g.drawCenteredTextWithShadow(textRenderer, m, width / 2, y + 88, res >= 3 ? 0xFF7CFF7C : 0xFFFFB0B0);
	}
}
