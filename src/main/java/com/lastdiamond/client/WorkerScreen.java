package com.lastdiamond.client;

import com.lastdiamond.entity.PrisonerEntity;
import com.lastdiamond.entity.WorkerScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

/** Инвентарь помощника: здоровье, броня, руки, рюкзак. */
public class WorkerScreen extends HandledScreen<WorkerScreenHandler> {
	public WorkerScreen(WorkerScreenHandler h, PlayerInventory inv, Text title) {
		super(h, inv, title);
		backgroundWidth = 176;
		backgroundHeight = 232;
	}

	@Override
	protected void init() {
		super.init();
		playerInventoryTitleY = 138;
	}

	@Override
	protected void drawBackground(DrawContext g, float delta, int mx, int my) {
		int x = this.x, y = this.y;
		g.fill(x, y, x + backgroundWidth, y + backgroundHeight, 0xFFC6C6C6);
		g.drawBorder(x, y, backgroundWidth, backgroundHeight, 0xFF373737);
		for (Slot s : handler.slots) {
			g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF373737);
			g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF8B8B8B);
		}
		PrisonerEntity w = handler.worker;
		if (w != null) {
			g.fill(x + 30, y + 18, x + 98, y + 90, 0xFF1B1B26);
			InventoryScreen.drawEntity(g, x + 30, y + 18, x + 98, y + 90, 30, 0.0625f, mx, my, w);
		}
	}

	@Override
	protected void drawForeground(DrawContext g, int mx, int my) {
		g.drawText(textRenderer, title, 8, 6, 0xFF404040, false);
		g.drawText(textRenderer, Text.translatable("gui.lastdiamond.worker.bag"), 8, 88, 0xFF404040, false);
		g.drawText(textRenderer, playerInventoryTitle, 8, 138, 0xFF404040, false);
		PrisonerEntity w = handler.worker;
		if (w == null) return;
		int hp = (int) Math.ceil(w.getHealth()), max = (int) w.getMaxHealth();
		g.drawText(textRenderer, Text.translatable("gui.lastdiamond.worker.health", hp, max), 104, 58, 0xFFB01E28, false);
		float f = Math.max(0f, Math.min(1f, w.getHealth() / w.getMaxHealth()));
		g.fill(104, 70, 170, 76, 0xFF373737);
		g.fill(105, 71, 105 + (int) (64 * f), 75, 0xFFD02030);
		g.drawText(textRenderer, Text.translatable("gui.lastdiamond.worker.armor", w.getArmor()), 104, 80, 0xFF404040, false);
	}

	@Override
	public void render(DrawContext g, int mx, int my, float delta) {
		super.render(g, mx, my, delta);
		drawMouseoverTooltip(g, mx, my);
	}
}
