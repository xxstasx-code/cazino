package com.lastdiamond.client;

import com.lastdiamond.Upgrades;
import com.lastdiamond.entity.UpgraderScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

/** Апгрейдер: слот для предмета, ползунок шанса кнопками −/+ (шаг 5%), превью результата. */
public class UpgraderScreen extends HandledScreen<UpgraderScreenHandler> {
	private static int chance = 50;

	public UpgraderScreen(UpgraderScreenHandler h, PlayerInventory inv, Text title) {
		super(h, inv, title);
		backgroundWidth = 176; backgroundHeight = 180;
	}

	@Override
	protected void init() {
		super.init();
		playerInventoryTitleY = 86;
		addDrawableChild(ButtonWidget.builder(Text.literal("−"), b -> chance = Math.max(5, chance - 5)).dimensions(x + 8, y + 58, 20, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> chance = Math.min(95, chance + 5)).dimensions(x + 148, y + 58, 20, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.upgrader.go"), b ->
			client.interactionManager.clickButton(handler.syncId, chance)).dimensions(x + 32, y + 58, 112, 20).build());
	}

	@Override
	protected void drawBackground(DrawContext g, float delta, int mx, int my) {
		g.fill(x, y, x + backgroundWidth, y + backgroundHeight, 0xFFC6C6C6);
		g.drawBorder(x, y, backgroundWidth, backgroundHeight, 0xFF373737);
		for (Slot s : handler.slots) {
			g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF373737);
			g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF8B8B8B);
		}
		ItemStack prev = Upgrades.preview(handler.inputStack(), chance);
		g.drawText(textRenderer, "→", x + 104, y + 38, 0xFF404040, false);
		g.fill(x + 126, y + 33, x + 144, y + 51, 0xFF373737);
		if (!prev.isEmpty()) { g.drawItem(prev, x + 127, y + 34); g.drawItemInSlot(textRenderer, prev, x + 127, y + 34); }
	}

	@Override
	protected void drawForeground(DrawContext g, int mx, int my) {
		g.drawText(textRenderer, title, 8, 6, 0xFF404040, false);
		g.drawText(textRenderer, Text.translatable("gui.lastdiamond.upgrader.chance", chance), 8, 40, 0xFF303030, false);
		g.drawText(textRenderer, playerInventoryTitle, 8, 86, 0xFF404040, false);
		if (handler.inputStack().isEmpty()) g.drawText(textRenderer, Text.translatable("gui.lastdiamond.upgrader.hint"), 8, 22, 0xFF707070, false);
		else if (Upgrades.preview(handler.inputStack(), chance).isEmpty()) g.drawText(textRenderer, Text.translatable("gui.lastdiamond.upgrader.none"), 8, 22, 0xFFB01E28, false);
	}

	@Override
	public void render(DrawContext g, int mx, int my, float delta) {
		super.render(g, mx, my, delta);
		drawMouseoverTooltip(g, mx, my);
	}
}
