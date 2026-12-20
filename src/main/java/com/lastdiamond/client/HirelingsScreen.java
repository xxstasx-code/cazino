package com.lastdiamond.client;

import com.lastdiamond.entity.PrisonerEntity;
import com.lastdiamond.net.OpenInventoryC2S;
import com.lastdiamond.net.SetTaskC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.List;

/** Меню помощников: слева список, справа задания (в две колонки), «Позвать» и «Инвентарь». Клавиша «[» / «{». */
public class HirelingsScreen extends Screen {
	private static final int W = 316, H = 176;
	private List<PrisonerEntity> list = List.of();
	private int selectedId = -1, sig;

	public HirelingsScreen() { super(Text.translatable("gui.lastdiamond.hire.title")); }

	private List<PrisonerEntity> find() {
		var mc = client;
		return mc.world.getEntitiesByClass(PrisonerEntity.class, mc.player.getBoundingBox().expand(96),
			e -> e.getState() == PrisonerEntity.HIRED && mc.player.getUuid().equals(e.getOwnerUuid()));
	}

	private int signature() {
		int h = 0;
		for (PrisonerEntity e : find()) h = h * 31 + e.getId() * 7 + e.getTask();
		return h;
	}

	@Override
	protected void init() {
		list = find();
		sig = signature();
		int x = (width - W) / 2, y = (height - H) / 2;
		for (int i = 0; i < Math.min(list.size(), 7); i++) {
			PrisonerEntity e = list.get(i);
			MutableText label = Text.literal((e.getId() == selectedId ? "▶ " : "") + "#" + (i + 1) + " ")
				.append(Text.translatable("gui.lastdiamond.hire.task." + e.getTask()));
			addDrawableChild(ButtonWidget.builder(label, b -> { selectedId = e.getId(); clearAndInit(); })
				.dimensions(x + 8, y + 30 + i * 20, 118, 18).build());
		}
		if (selectedId >= 0) {
			for (int t = 0; t < PrisonerEntity.TASKS; t++) {
				final int task = t;
				addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.hire.task." + t), b -> send(task))
					.dimensions(x + 134 + (t % 2) * 90, y + 30 + (t / 2) * 22, 88, 20).build());
			}
			addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.hire.recall"), b -> send(9))
				.dimensions(x + 134, y + 30 + 4 * 22, 88, 20).build());
			addDrawableChild(ButtonWidget.builder(Text.translatable("gui.lastdiamond.hire.inventory"),
				b -> ClientPlayNetworking.send(new OpenInventoryC2S(selectedId))).dimensions(x + 224, y + 30 + 4 * 22, 88, 20).build());
		}
	}

	private void send(int task) { ClientPlayNetworking.send(new SetTaskC2S(selectedId, task)); }

	@Override public boolean shouldPause() { return false; }

	@Override
	public void tick() {
		if (client.world == null) return;
		if (signature() != sig) clearAndInit();
	}

	@Override
	public void renderBackground(DrawContext g, int mx, int my, float d) {
		super.renderBackground(g, mx, my, d);
		int x = (width - W) / 2, y = (height - H) / 2;
		g.fill(x, y, x + W, y + H, 0xE0150A25);
		g.drawBorder(x, y, W, H, 0xFFFF3DAA);
		g.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 10, 0xFFFFD54A);
		if (list.isEmpty())
			g.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.hire.none", PrisonerEntity.HIRE_COST), width / 2, y + 80, 0xFFFFFFFF);
		else if (selectedId >= 0) {
			for (PrisonerEntity e : list) if (e.getId() == selectedId)
				g.drawTextWithShadow(textRenderer, Text.translatable("gui.lastdiamond.worker.health", (int) Math.ceil(e.getHealth()), (int) e.getMaxHealth()), x + 134, y + 140, 0xFFFF8080);
		}
	}
}
