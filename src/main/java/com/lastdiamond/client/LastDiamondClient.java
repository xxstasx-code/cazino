package com.lastdiamond.client;

import com.lastdiamond.LastDiamond;
import com.lastdiamond.ModEntities;
import com.lastdiamond.ModScreens;
import com.lastdiamond.net.*;
import com.lastdiamond.net.SpinResultS2C;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class LastDiamondClient implements ClientModInitializer {
	public static KeyBinding OPEN_HIRELINGS;

	@Override
	public void onInitializeClient() {
		LastDiamond.slotOpener = pos -> MinecraftClient.getInstance().setScreen(new SlotMachineScreen(pos));
		LastDiamond.gameOpener = (game, pos) -> MinecraftClient.getInstance().setScreen(switch (game) {
			case 0 -> new PlinkoScreen(pos); case 1 -> new BlackjackScreen(pos); case 2 -> new RouletteScreen(pos);
			case 3 -> new CashierScreen(pos); default -> new PokerScreen(pos); });
		HandledScreens.register(ModScreens.WORKER, WorkerScreen::new);
		HandledScreens.register(ModScreens.UPGRADER, UpgraderScreen::new);
		QuestHud.init();
		ClientTickEvents.END_CLIENT_TICK.register(c -> { if (ClientState.screamer > 0) ClientState.screamer--; });
		ClientPlayNetworking.registerGlobalReceiver(SyncS2C.ID, (p, ctx) -> {
			ClientState.debt = p.debt(); ClientState.daysLeft = p.daysLeft();
			for (int i = 0; i < com.lastdiamond.Quests.COUNT && 2 * i + 1 < p.quests().size(); i++) {
				ClientState.qState[i] = p.quests().get(2 * i); ClientState.qProg[i] = p.quests().get(2 * i + 1);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(ScreamerS2C.ID, (p, ctx) -> ClientState.screamer = 40);
		ClientPlayNetworking.registerGlobalReceiver(OpenQuestsS2C.ID, (p, ctx) -> MinecraftClient.getInstance().setScreen(new QuestScreen()));

		// Клавиша «[» (на большинстве раскладок «{» — это Shift+[). Меняется в настройках управления.
		OPEN_HIRELINGS = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.lastdiamond.hirelings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_BRACKET, "key.categories.lastdiamond"));
		ClientTickEvents.END_CLIENT_TICK.register(c -> {
			while (OPEN_HIRELINGS.wasPressed()) {
				if (c.player != null && c.currentScreen == null) c.setScreen(new HirelingsScreen());
			}
		});

		ClientPlayNetworking.registerGlobalReceiver(SpinResultS2C.ID, (p, ctx) -> {
			if (SlotMachineScreen.current != null) SlotMachineScreen.current.onResult(p);
		});

		ClientPlayNetworking.registerGlobalReceiver(GameResultS2C.ID, (p, ctx) -> {
			if (CasinoScreen.current != null) CasinoScreen.current.onResult(p);
		});
		EntityRendererRegistry.register(ModEntities.DICE, FlyingItemEntityRenderer::new);
		EntityRendererRegistry.register(ModEntities.GUARD, c -> new PersonRenderer<>(c, LastDiamond.id("textures/entity/guard.png"), 1f));
		EntityRendererRegistry.register(ModEntities.SHADY_DEALER, c -> new PersonRenderer<>(c, LastDiamond.id("textures/entity/shady_dealer.png"), 1f));
		EntityRendererRegistry.register(ModEntities.THROWN_CARD, ThrownCardRenderer::new);
		EntityRendererRegistry.register(ModEntities.CHIP_PROJECTILE, FlyingItemEntityRenderer::new);
		EntityRendererRegistry.register(ModEntities.CROUPIER, c -> new PersonRenderer<>(c, LastDiamond.id("textures/entity/croupier.png"), 1f));
		EntityRendererRegistry.register(ModEntities.PRISONER, c -> new PersonRenderer<>(c, LastDiamond.id("textures/entity/prisoner.png"), 1f));
		EntityRendererRegistry.register(ModEntities.CASINO_OWNER, c -> new PersonRenderer<>(c, LastDiamond.id("textures/entity/casino_owner.png"), 1.25f));
	}
}
