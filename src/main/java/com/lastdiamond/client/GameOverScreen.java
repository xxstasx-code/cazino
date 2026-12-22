package com.lastdiamond.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

/** Кат-сцена «GAME OVER» на весь экран. */
public class GameOverScreen extends Screen {
	private int t;

	public GameOverScreen() { super(Text.literal("Game Over")); }

	@Override protected void init() { if (t == 0 && client != null) client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_WITHER_DEATH, 0.7f)); }
	@Override public boolean shouldPause() { return false; }
	@Override public boolean shouldCloseOnEsc() { return t > 50; }
	@Override public void tick() { if (++t > 190) close(); }

	@Override
	public void renderBackground(DrawContext g, int mx, int my, float d) {
		int w = width, h = height;
		float time = t + d;
		int fade = (int) Math.min(255, time * 9);
		g.fill(0, 0, w, h, (fade << 24));
		int glow = (int) (40 + 30 * Math.sin(time * 0.3)) & 0xFF;
		if (time > 20) g.fill(0, h / 2 - 40, w, h / 2 + 40, (glow << 24) | 0x600000);
	}

	@Override
	public void render(DrawContext g, int mx, int my, float d) {
		renderBackground(g, mx, my, d);
		float time = t + d;
		if (time < 15) return;
		float scale = 6f + Math.min(2f, (time - 15) * 0.03f);
		int shake = time < 60 ? (int) (Math.sin(time * 2.1) * 3) : 0;
		int alpha = (int) Math.min(255, (time - 15) * 8);
		g.getMatrices().push();
		g.getMatrices().translate(width / 2f + shake, height / 2f - 20, 0);
		g.getMatrices().scale(scale, scale, 1f);
		g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.gameover"), 0, -4, (alpha << 24) | 0xE01010);
		g.getMatrices().pop();
		if (time > 70) g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.gameover.sub"), width / 2, height / 2 + 40, 0xFFB0B0B0);
	}
}
