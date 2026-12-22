package com.lastdiamond;

import com.lastdiamond.entity.PrisonerEntity;
import com.lastdiamond.net.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.minecraft.server.command.CommandManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.mob.Monster;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.gen.structure.Structure;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class LastDiamond implements ModInitializer {
	public static final String ID = "lastdiamond";
	/** Заполняется клиентом: открывает экран автомата. */
	public static Consumer<BlockPos> slotOpener = null;
	/** Открывает экран игры (0 плинко, 1 блэкджек, 2 рулетка, 3 касса). */
	public static BiConsumer<Integer, BlockPos> gameOpener = null;

	public static Identifier id(String p) { return Identifier.of(ID, p); }

	@Override
	public void onInitialize() {
		ModBlocks.init();
		ModEntities.init();
		ModItems.init();
		ModEffects.init();
		ModScreens.init();
		ModGroup.init();

		PayloadTypeRegistry.playC2S().register(SpinC2S.ID, SpinC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(SetTaskC2S.ID, SetTaskC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(GameActionC2S.ID, GameActionC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(RouletteBetC2S.ID, RouletteBetC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(OpenInventoryC2S.ID, OpenInventoryC2S.CODEC);
		PayloadTypeRegistry.playS2C().register(GameResultS2C.ID, GameResultS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(SyncS2C.ID, SyncS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(HudS2C.ID, HudS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(OpenUiS2C.ID, OpenUiS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(EndS2C.ID, EndS2C.CODEC);
		PayloadTypeRegistry.playC2S().register(UiActionC2S.ID, UiActionC2S.CODEC);
		PayloadTypeRegistry.playS2C().register(ScreamerS2C.ID, ScreamerS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(OpenQuestsS2C.ID, OpenQuestsS2C.CODEC);
		PayloadTypeRegistry.playC2S().register(QuestAcceptC2S.ID, QuestAcceptC2S.CODEC);
		PayloadTypeRegistry.playS2C().register(SpinResultS2C.ID, SpinResultS2C.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(SpinC2S.ID, (p, ctx) -> SlotLogic.spin(ctx.player(), p.pos(), p.bet()));
		ServerPlayNetworking.registerGlobalReceiver(SetTaskC2S.ID, (p, ctx) -> {
			Entity e = ctx.player().getWorld().getEntityById(p.entityId());
			if (e instanceof PrisonerEntity pr && pr.isOwnedBy(ctx.player()) && pr.distanceTo(ctx.player()) < 96) {
				if (p.task() == 9) pr.recall(ctx.player());
				else if (p.task() >= 0 && p.task() < PrisonerEntity.TASKS) pr.setTask(p.task());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(GameActionC2S.ID, (p, ctx) -> GameLogic.handle(ctx.player(), p));
		ServerPlayNetworking.registerGlobalReceiver(OpenInventoryC2S.ID, (p, ctx) -> {
			Entity e = ctx.player().getWorld().getEntityById(p.entityId());
			if (e instanceof PrisonerEntity pr && pr.isOwnedBy(ctx.player()) && pr.distanceTo(ctx.player()) < 96) pr.openInventory(ctx.player());
		});
		ServerPlayNetworking.registerGlobalReceiver(RouletteBetC2S.ID, (p, ctx) -> GameLogic.roulette(ctx.player(), p.pos(), p.bets()));
		ServerPlayNetworking.registerGlobalReceiver(UiActionC2S.ID, (p, ctx) -> {
			ServerPlayerEntity pl = ctx.player();
			switch (p.kind()) {
				case 1 -> Shop.buy(pl, p.a());
				case 2 -> Economy.setCosmetic(pl, p.a(), p.b());
				case 3 -> Economy.shredder(pl, p.a(), p.b());
				case 4 -> RunManager.elevator(pl, p.a());
				case 5 -> RunManager.finale(pl, p.a());
				default -> {}
			}
		});
		net.fabricmc.fabric.api.message.v1.ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
			if (Economy.mouthSold(sender)) { sender.sendMessage(net.minecraft.text.Text.translatable("msg.lastdiamond.no_mouth"), true); return false; }
			return true;
		});
		ServerPlayNetworking.registerGlobalReceiver(QuestAcceptC2S.ID, (p, ctx) -> Quests.accept(ctx.player(), p.id()));

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			Quests.sync(handler.player);
			Economy.schedule(handler.player); // квартал, коробка, $100 — сразу после входа
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) ->
			dispatcher.register(CommandManager.literal("casino").executes(ctx -> { ServerPlayerEntity pl = ctx.getSource().getPlayerOrThrow(); if (!Economy.pd(pl).inRun) Economy.goHome(pl, false); return 1; })));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTicks() % 200 == 0) Loans.tick(server);
			PokerLogic.tick(server);
			Economy.tick(server);
			RunManager.tick(server);
		});
		// квест «убить монстров»
		ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killed) -> {
			if (entity instanceof ServerPlayerEntity p && killed instanceof Monster) Quests.add(p, 5, 1);
		});
		// триггер охраны: ломание казино
		TagKey<Structure> casino = TagKey.of(RegistryKeys.STRUCTURE, id("casino"));
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
			if (world instanceof ServerWorld sw && sw.getStructureAccessor().getStructureContaining(pos, casino).hasChildren())
				CasinoData.trigger(sw, player, "break");
		});
	}
}
