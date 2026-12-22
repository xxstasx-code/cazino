package com.lastdiamond;

import com.lastdiamond.net.EndS2C;
import com.lastdiamond.net.OpenUiS2C;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

/** Забег: «день» в казино, квота, лифт между этажами, финал на $10 000 000. */
public class RunManager {
	/** Посадка в лимузин: начинается день. */
	public static void start(ServerPlayerEntity p) {
		CasinoData.PlayerData d = Economy.pd(p);
		if (d.finished) { p.sendMessage(Text.translatable("msg.lastdiamond.finished"), true); return; }
		if (d.inRun) { p.sendMessage(Text.translatable("msg.lastdiamond.already_in"), true); return; }
		d.inRun = true; d.runLeft = Economy.DAY_TICKS; d.floor = 1;
		d.devilNext = d.screwdriver = d.taser = d.confidence = d.bonusDraw = false;
		CasinoData.get(p.server).markDirty();
		p.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0, false, false, false));
		p.sendMessage(Text.translatable("msg.lastdiamond.limo", Economy.quota(d.day)), false);
		goFloor(p, 1);
	}

	public static void goFloor(ServerPlayerEntity p, int floor) {
		ServerWorld w = Economy.dim(p.server);
		if (w == null) return;
		FloorBuilder.build(w, floor);
		p.teleport(w, FloorBuilder.arrivalX(floor), 64, FloorBuilder.ARRIVAL_Z, 180f, 0f);
		Economy.pd(p).floor = floor;
		CasinoData.get(p.server).markDirty();
		Economy.hud(p);
	}

	public static void elevator(ServerPlayerEntity p, int floor) {
		CasinoData.PlayerData d = Economy.pd(p);
		if (!d.inRun) return;
		if (floor == 0) { // выйти: только если квота выполнена
			if (d.balance >= Economy.quota(d.day)) endDay(p); else p.sendMessage(Text.translatable("msg.lastdiamond.quota_first", Economy.quota(d.day)), true);
			return;
		}
		boolean ok = floor >= 1 && floor <= Economy.maxFloor(d) || (floor == 10 && d.balance >= Economy.GOAL);
		if (!ok) { p.sendMessage(Text.translatable("msg.lastdiamond.floor_locked"), true); return; }
		p.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 30, 0, false, false, false));
		goFloor(p, floor);
	}

	public static void tick(MinecraftServer s) {
		for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
			CasinoData.PlayerData d = Economy.pd(p);
			if (!d.inRun) continue;
			if (--d.runLeft <= 0) { endDay(p); continue; }
			if (d.runLeft % 20 == 0) Economy.hud(p);
		}
	}

	/** Конец дня: выполнил квоту — билеты и новый этаж, нет — Game Over. */
	public static void endDay(ServerPlayerEntity p) {
		CasinoData.PlayerData d = Economy.pd(p);
		long quota = Economy.quota(d.day);
		d.inRun = false; d.runLeft = 0;
		d.devilNext = d.screwdriver = d.taser = d.confidence = d.bonusDraw = false;
		if (d.balance >= quota) {
			int bonus = 3 + (int) Math.min(50, (d.balance - quota) / 100); // 1 билет за каждые лишние $100
			d.tickets += bonus;
			d.day++;
			p.sendMessage(Text.translatable("msg.lastdiamond.day_ok", quota, bonus, Economy.quota(d.day)), false);
			Economy.goHome(p, false);
		} else {
			gameOver(p);
			return;
		}
		CasinoData.get(p.server).markDirty();
		Economy.hud(p);
	}

	/** Провал: полный сброс забега, кат-сцена Game Over. */
	public static void gameOver(ServerPlayerEntity p) {
		CasinoData.PlayerData d = Economy.pd(p);
		d.balance = 100; d.day = 1; d.inRun = false; d.runLeft = 0; d.partsSold = 0; d.finished = false;
		d.devilNext = d.screwdriver = d.taser = d.confidence = d.bonusDraw = false;
		CasinoData.get(p.server).markDirty();
		Economy.applyParts(p);
		ServerPlayNetworking.send(p, new EndS2C(2));
		Economy.goHome(p, true);
		Economy.hud(p);
	}

	public static void openFinale(ServerPlayerEntity p) {
		CasinoData.PlayerData d = Economy.pd(p);
		if (!d.inRun || d.balance < Economy.GOAL) { p.sendMessage(Text.translatable("msg.lastdiamond.floor_locked"), true); return; }
		ServerPlayNetworking.send(p, new OpenUiS2C(5));
	}

	/** Финал: 0 — сохранить деньги, 1 — удвоить (орёл или решка). */
	public static void finale(ServerPlayerEntity p, int choice) {
		CasinoData.PlayerData d = Economy.pd(p);
		if (!d.inRun || d.balance < Economy.GOAL) return;
		if (choice == 1) {
			if (!p.getRandom().nextBoolean()) { gameOver(p); return; }
			d.balance *= 2;
			ServerPlayNetworking.send(p, new EndS2C(1));
		} else ServerPlayNetworking.send(p, new EndS2C(0));
		d.finished = true; d.inRun = false;
		CasinoData.get(p.server).markDirty();
		Economy.goHome(p, false);
		Economy.hud(p);
	}
}
